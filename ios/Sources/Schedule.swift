import Foundation

enum Term {
    static let id = "2026-2027-1"
    static let weeks = 1...20
    static let weekdays = ["周一", "周二", "周三", "周四", "周五", "周六", "周日"]
    static let calendar: Calendar = {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "Asia/Shanghai")!
        return calendar
    }()
    static let start = calendar.date(from: DateComponents(year: 2026, month: 8, day: 31))!
    static let starts = ["08:30","09:15","10:10","10:55","14:15","15:00","15:55","16:35","18:05","18:45","19:40","20:20"]
    static let ends = ["09:10","09:55","10:50","11:35","14:55","15:40","16:35","17:15","18:45","19:25","20:20","21:00"]

    static func offset(_ date: Date) -> Int {
        calendar.dateComponents([.day], from: start, to: calendar.startOfDay(for: date)).day!
    }

    static func date(week: Int, day: Int) -> Date {
        calendar.date(byAdding: .day, value: (week - 1) * 7 + day - 1, to: start)!
    }

    static func label(_ date: Date, compact: Bool = false) -> String {
        let month = calendar.component(.month, from: date)
        let day = calendar.component(.day, from: date)
        return compact ? "\(month)/\(day)" : "\(month)月\(day)日"
    }

    static func clock(_ date: Date) -> String {
        let parts = calendar.dateComponents([.hour, .minute], from: date)
        return String(format: "%02d:%02d", parts.hour!, parts.minute!)
    }
}

enum Campus: Int, CaseIterable, Codable {
    case qingyuan, tianhe, huadu, international

    var name: String { ["清远校区","天河校区","花都校区","国际校区"][rawValue] }

    func delayed(_ room: String) -> Bool {
        let field = room.contains("运动场") || room.contains("操场")
        switch self {
        case .qingyuan:
            return field || room.range(of: "融新|融创|(?<![0-9０-９])1[23][#＃]|体育馆", options: .regularExpression) != nil
        case .tianhe:
            return field || room.range(of: "(?<![0-9０-９])2(号楼|-)", options: .regularExpression) != nil
        case .huadu:
            return field || room.range(of: "(?<![0-9０-９])1[056](号楼|-)", options: .regularExpression) != nil
        case .international:
            return !field && !room.contains("教学楼")
        }
    }
}

struct ScheduleError: LocalizedError {
    let errorDescription: String?
    init(_ message: String) { errorDescription = message }
}

struct Course: Codable, Identifiable {
    // IDs only identify rows during a session. Both clients exchange course fields.
    let id = UUID()
    var name = ""
    var teacher = ""
    var room = ""
    var day = 1
    var first = 1
    var last = 2
    var weeks = Array(Term.weeks)

    enum CodingKeys: String, CodingKey { case name, teacher, room, day, first, last, weeks }

    func validated(newEntry: Bool = false) throws -> Course {
        var copy = self
        copy.name = name.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !copy.name.isEmpty else { throw ScheduleError("请填写课程名称。") }
        if newEntry && [name, teacher, room].contains(where: { $0.unicodeScalars.count > 500 }) {
            throw ScheduleError("课程名、教师和教室每项最多 500 个字符。")
        }
        guard (1...7).contains(day), first >= 1, last >= first, last <= 12 else {
            throw ScheduleError("星期或节次有误，请检查起止节次。")
        }
        guard !weeks.isEmpty, weeks.count <= 20, Set(weeks).count == weeks.count,
              weeks.allSatisfy(Term.weeks.contains) else {
            throw ScheduleError("请在第 1 至 20 周中选择上课周次，周次不能重复。")
        }
        copy.weeks.sort()
        return copy
    }

    func start(_ campus: Campus) -> String {
        if (3...4).contains(first), campus.delayed(room) { return first == 3 ? "10:30" : "11:15" }
        return Term.starts[first - 1]
    }

    func end(_ campus: Campus) -> String {
        if (3...4).contains(last), campus.delayed(room) { return last == 3 ? "11:10" : "11:55" }
        return Term.ends[last - 1]
    }

    func time(_ campus: Campus) -> String { "\(start(campus))–\(end(campus))" }
    var periods: String { first == last ? "第 \(first) 节" : "第 \(first)–\(last) 节" }

    var weekText: String {
        var ranges: [ClosedRange<Int>] = []
        for week in weeks.sorted() {
            if let old = ranges.last, old.upperBound + 1 == week {
                ranges[ranges.count - 1] = old.lowerBound...week
            } else {
                ranges.append(week...week)
            }
        }
        return ranges.map { $0.lowerBound == $0.upperBound ? "\($0.lowerBound)" : "\($0.lowerBound)–\($0.upperBound)" }
            .joined(separator: "、") + " 周"
    }

    func conflicts(with other: Course, on campus: Campus) -> Bool {
        day == other.day && start(campus) < other.end(campus) && other.start(campus) < end(campus)
            && !Set(weeks).isDisjoint(with: other.weeks)
    }
}

struct Schedule {
    var campus: Campus = .qingyuan
    var imported: [Course] = []
    var active = true
    var custom: [Course] = []

    var courses: [Course] { (active ? imported : []) + custom }

    func classes(week: Int, day: Int) -> [Course] {
        courses.filter { $0.day == day && $0.weeks.contains(week) }.sorted {
            ($0.start(campus), $0.end(campus), $0.name) < ($1.start(campus), $1.end(campus), $1.name)
        }
    }

    func nextDay(after offset: Int) -> Int? {
        guard offset < 139 else { return nil }
        let items = courses
        return (max(0, offset + 1)..<140).first { index in
            items.contains { $0.day == index % 7 + 1 && $0.weeks.contains(index / 7 + 1) }
        }
    }

    func conflict(for course: Course) -> Course? {
        courses.first { $0.id != course.id && $0.conflicts(with: course, on: campus) }
    }

    // A semester-wide order keeps repeated names consistent across weeks and classrooms.
    var slots: [String: Int] {
        let names = Set((imported + custom).map(\.name)).sorted()
        return Dictionary(uniqueKeysWithValues: names.enumerated().map { ($1, $0) })
    }
}
