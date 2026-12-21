import Foundation

// The personal timetable uses the same schema as the official-page parser in Android 3.2.44.
private struct Personal: Codable {
    var format = "gdcp-personal-timetable"
    var version = 1
    var semester = Term.id
    var courses: [Row]

    struct Row: Codable {
        let name, teacher, position: String
        let day: Int
        let sections, weeks: [Int]

        func course() throws -> Course {
            guard let first = sections.first, let last = sections.last,
                  first >= 1, last <= 12, first <= last, sections == Array(first...last),
                  name.utf16.count <= 200, teacher.utf16.count <= 200, position.utf16.count <= 300 else {
                throw ScheduleError("教务课程的节次或文字长度有误。")
            }
            return try Course(name: name, teacher: teacher, room: position, day: day,
                              first: first, last: last, weeks: weeks).validated()
        }
    }

    func checked() throws -> [Course] {
        guard format == "gdcp-personal-timetable", version == 1, semester == Term.id,
              (1...2000).contains(courses.count) else {
            throw ScheduleError("未找到本学期的广交个人课表，原有课程已保留。")
        }
        return try courses.map { try $0.course() }
    }
}

private struct Backup: Codable {
    struct Settings: Codable { let className: String; let campus: Campus }
    struct Catalog: Codable {
        struct Group: Codable { let name: String; let courses: [[Int]] }
        let classes: [Group]
    }

    var format = "gdcp-timetable-backup"
    var version = 1
    var semester = Term.id
    let settings: Settings
    let groups: [String: [String: String]]
    let custom: [String: [Course]]
    var catalog: Catalog?
    var jwPersonal: Personal?
    var jwActive: Bool?

    func checked() throws -> Schedule {
        let name = settings.className
        guard format == "gdcp-timetable-backup", version == 1, semester == Term.id else {
            throw ScheduleError("备份的学校、版本或学期不符。")
        }
        // Class catalogues cannot be round-tripped in the personal client.
        if let catalog {
            guard catalog.classes.count == 1, catalog.classes.first?.name == name,
                  catalog.classes.first?.courses.isEmpty == true else {
                throw ScheduleError("此备份包含班级课表，请改用个人课表 JSON。")
            }
        }
        guard name == "我的课表", groups.allSatisfy({ $0.key == name && $0.value.isEmpty }),
              custom.keys.allSatisfy({ $0 == name }), (custom[name]?.count ?? 0) <= 10000,
              jwActive != true || jwPersonal != nil else {
            throw ScheduleError("备份不是完整的广交个人课表，无法恢复。")
        }
        return try Schedule(campus: settings.campus, imported: jwPersonal?.checked() ?? [],
                            active: jwActive ?? (jwPersonal != nil),
                            custom: (custom[name] ?? []).map { try $0.validated() })
    }
}

enum Transfer {
    static let maxSize = 4 * 1024 * 1024
    case personal([Course])
    case backup(Schedule)

    static func read(_ url: URL) throws -> Transfer {
        let access = url.startAccessingSecurityScopedResource()
        defer { if access { url.stopAccessingSecurityScopedResource() } }
        let file = try FileHandle(forReadingFrom: url)
        defer { try? file.close() }
        let data = try file.read(upToCount: maxSize + 1) ?? Data()
        return try parse(data)
    }

    static func parse(_ data: Data) throws -> Transfer {
        guard data.count <= maxSize else { throw ScheduleError("文件不能超过 4 MiB。") }
        guard String(data: data, encoding: .utf8) != nil, !data.contains(0) else {
            throw ScheduleError("请选择 UTF-8 编码的 JSON 文件。")
        }
        let decoder = JSONDecoder()
        struct Header: Decodable { let format: String }
        do {
            switch try decoder.decode(Header.self, from: data).format {
            case "gdcp-personal-timetable":
                return .personal(try decoder.decode(Personal.self, from: data).checked())
            case "gdcp-timetable-backup":
                return .backup(try decoder.decode(Backup.self, from: data).checked())
            default:
                throw ScheduleError("仅支持广交个人课表 JSON 和个人课表备份。")
            }
        } catch is DecodingError {
            throw ScheduleError("文件内容不完整或格式错误，请重新导出。")
        }
    }

    func applying(to current: Schedule) -> Schedule {
        switch self {
        case let .backup(replacement): return replacement
        case let .personal(courses):
            var updated = current
            updated.imported = courses
            updated.active = true
            return updated
        }
    }

    static func encode(_ schedule: Schedule) throws -> Data {
        let name = "我的课表"
        let encoder = JSONEncoder()
        encoder.outputFormatting = [.sortedKeys, .withoutEscapingSlashes]
        var backup = Backup(settings: .init(className: name, campus: schedule.campus),
                            groups: [:], custom: [name: schedule.custom])
        if !schedule.imported.isEmpty {
            let personal = Personal(courses: schedule.imported.map {
                Personal.Row(name: $0.name, teacher: $0.teacher, position: $0.room, day: $0.day,
                             sections: Array($0.first...$0.last), weeks: $0.weeks)
            })
            guard try encoder.encode(personal).count <= 1024 * 1024 else {
                throw ScheduleError("教务数据超过 1 MiB，无法保存。")
            }
            backup.jwPersonal = personal
            backup.jwActive = schedule.active
        }
        let data = try encoder.encode(backup)
        guard data.count <= maxSize else { throw ScheduleError("课表超过 4 MiB，未写入更改。") }
        return data
    }
}
