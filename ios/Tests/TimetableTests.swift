import XCTest
import WebKit
@testable import Timetable

final class TimetableTests: XCTestCase {
    private let personal = """
    {"format":"gdcp-personal-timetable","version":1,"semester":"2026-2027-1","courses":[
      {"name":"示例外语","teacher":"教师甲","position":"示例楼","day":1,"sections":[3,4],"weeks":[1,3,5]}
    ]}
    """

    func testShanghaiTermBoundaries() {
        XCTAssertEqual(Term.offset(Term.date(week: 1, day: 1)), 0)
        XCTAssertEqual(Term.offset(Term.date(week: 20, day: 7)), 139)
        XCTAssertEqual(Term.label(Term.date(week: 17, day: 1)), "12月21日")
        let shanghaiMidnight = Term.date(week: 17, day: 1)
        XCTAssertEqual(Term.offset(shanghaiMidnight.addingTimeInterval(-1)), 111)
        XCTAssertEqual(Term.offset(shanghaiMidnight), 112)
        XCTAssertEqual(Term.clock(shanghaiMidnight), "00:00")
    }

    func testDelayedRoomsAndChronologicalOrder() {
        XCTAssertTrue(Campus.qingyuan.delayed("12＃101"))
        XCTAssertFalse(Campus.qingyuan.delayed("112＃101"))
        XCTAssertTrue(Campus.tianhe.delayed("2-303"))
        XCTAssertFalse(Campus.tianhe.delayed("12-303"))
        XCTAssertTrue(Campus.huadu.delayed("15号楼"))
        XCTAssertFalse(Campus.huadu.delayed("115号楼"))
        XCTAssertTrue(Campus.international.delayed("实训中心"))
        XCTAssertFalse(Campus.international.delayed("教学楼"))
        let delayed = Course(name: "实训", room: "操场", first: 3, last: 4)
        let standard = Course(name: "外语", room: "示例楼", first: 3, last: 4)
        let term = Schedule(custom: [delayed, standard])
        XCTAssertEqual(term.classes(week: 1, day: 1).map { $0.time(.qingyuan) }, ["10:10–11:35","10:30–11:55"])
    }

    func testRealTimeConflictAndWeekdays() {
        let first = Course(name: "示例理论", room: "操场", first: 3, last: 3, weeks: [1,3])
        var next = Course(name: "示例练习", first: 4, last: 4, weeks: [3])
        XCTAssertTrue(first.conflicts(with: next, on: .qingyuan))
        next.weeks = [2]
        XCTAssertFalse(first.conflicts(with: next, on: .qingyuan))
        next.weeks = [1]
        next.day = 2
        XCTAssertFalse(first.conflicts(with: next, on: .qingyuan))
        XCTAssertNil(Schedule(custom: [first]).conflict(for: first))
    }

    func testNextClassAndEndOfTerm() {
        let next = Schedule(custom: [Course(name: "示例外语", weeks: [17])])
        XCTAssertEqual(next.nextDay(after: 111), 112)
        XCTAssertNil(next.nextDay(after: 112))
        XCTAssertNil(next.nextDay(after: 139))
    }

    func testSemesterColorsAndOverlappingBlocks() {
        var courses = (1...18).map { Course(name: "示例课程\($0)") }
        courses.append(Course(name: "示例课程1", room: "另一间教室", day: 2))
        let data = Schedule(custom: courses)
        XCTAssertEqual(Set(data.slots.values).count, 18)
        XCTAssertEqual(data.slots, Schedule(custom: courses.reversed()).slots)
        let blocks = CourseBlock.layout(data.classes(week: 1, day: 1))
        XCTAssertEqual(blocks.count, 1)
        XCTAssertEqual(blocks.first?.rows.count, 18)
    }

    func testNewCourseLimitsAndWeekSelection() throws {
        var entry = Course(name: "  示例编程  ", room: String(repeating: "楼", count: 500), weeks: [20,3,1,2])
        let clean = try entry.validated(newEntry: true)
        XCTAssertEqual(clean.name, "示例编程")
        XCTAssertEqual(clean.weekText, "1–3、20 周")
        entry.room.append("楼")
        XCTAssertThrowsError(try entry.validated(newEntry: true))
        for invalid in [[], [0], [21], [2,2]] { entry.weeks = invalid; XCTAssertThrowsError(try entry.validated()) }
        XCTAssertThrowsError(try Course(name: "　 ").validated())
    }

    func testAndroidBackupRoundTripAndLegacyField() throws {
        let input = """
        {"format":"gdcp-timetable-backup","version":1,"semester":"2026-2027-1",
         "settings":{"className":"我的课表","campus":1},"groups":{},
         "catalog":{"classes":[{"name":"我的课表","courses":[]}],"strings":[]},
         "custom":{"我的课表":[{"name":"示例自习","room":"\(String(repeating:"楼",count:501))","teacher":"","day":2,"first":1,"last":2,"weeks":[1,2]}]},
         "jwActive":true,"jwPersonal":\(personal)}
        """
        let loaded = try Transfer.parse(Data(input.utf8)).applying(to: Schedule())
        let backup = try Transfer.encode(loaded)
        let copy = try Transfer.parse(backup).applying(to: Schedule())
        XCTAssertEqual(copy.campus, .tianhe)
        XCTAssertEqual(copy.custom.first?.room.count, 501)
        XCTAssertEqual(copy.imported.first?.name, "示例外语")
        XCTAssertEqual(copy.courses.count, 2)
        XCTAssertEqual(try Transfer.encode(copy), backup)
    }

    func testPersonalImportDoesNotRemoveCustomCourses() throws {
        let local = Schedule(campus: .huadu, custom: [Course(name: "手工课")])
        var next = try Transfer.parse(Data(personal.utf8)).applying(to: local)
        XCTAssertEqual(next.courses.count, 2)
        XCTAssertEqual(next.campus, .huadu)
        next.active = false
        let restored = try Transfer.parse(Transfer.encode(next)).applying(to: Schedule())
        XCTAssertEqual(restored.courses.map(\.name), ["手工课"])
        XCTAssertEqual(restored.imported.count, 1)
    }

    func testInvalidInputIsRejected() throws {
        for (part, replacement) in [("2026-2027-1","2025-2026-2"),("gdcp-","other-"),("[3,4]","[3,5]"),
                                    ("[3,4]","[0]"),("[1,3,5]","[21]"),("示例外语"," ")] {
            let file = personal.replacingOccurrences(of: part, with: replacement)
            XCTAssertThrowsError(try Transfer.parse(Data(file.utf8)))
        }
        XCTAssertThrowsError(try Transfer.parse(Data((personal+"{}").utf8)))
        XCTAssertThrowsError(try Transfer.parse(Data([0xC3,0x28])))
        var limit = Data(personal.utf8)
        limit.append(Data(repeating: 32, count: Transfer.maxSize - limit.count))
        XCTAssertNoThrow(try Transfer.parse(limit))
        limit.append(32)
        XCTAssertThrowsError(try Transfer.parse(limit))
        let backup = String(decoding: try Transfer.encode(Schedule()), as: UTF8.self)
        for (part,replacement) in [("\"campus\":0","\"campus\":7"),("\"custom\":","\"jwActive\":true,\"custom\":")] {
            XCTAssertThrowsError(try Transfer.parse(Data(backup.replacingOccurrences(of: part, with: replacement).utf8)))
        }
    }

    @MainActor
    func testLocalEditDeleteRelaunchAndFailedWrite() async throws {
        let folder = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString)
        defer { try? FileManager.default.removeItem(at: folder) }
        let store = ScheduleStore(folder: folder)
        var item = Course(name: "待编辑")
        try store.edit(item)
        item.name = "已编辑"
        try store.edit(item)
        let reopened = ScheduleStore(folder: folder)
        XCTAssertEqual(reopened.schedule.custom.map(\.name), ["已编辑"])
        item.name = ""
        XCTAssertThrowsError(try reopened.edit(item))
        XCTAssertEqual(reopened.schedule.custom.count, 1)
        try reopened.delete(XCTUnwrap(reopened.schedule.custom.first))
        XCTAssertTrue(ScheduleStore(folder: folder).schedule.custom.isEmpty)
        let file = folder.appendingPathComponent("PersonalTimetable/schedule.json")
        try Data("bad input".utf8).write(to: file)
        let broken = ScheduleStore(folder: folder)
        XCTAssertTrue(broken.loadFailed)
        XCTAssertThrowsError(try broken.edit(Course(name: "新课")))
        XCTAssertEqual(try Data(contentsOf: file), Data("bad input".utf8))
    }

    func testWebImportIsRestrictedToOfficialHTTPS() {
        XCTAssertTrue(SchoolPage.allows(SchoolPage.home, forImport: true))
        let auth = URL(string: "https://cas.gdcp.edu.cn/")
        XCTAssertTrue(SchoolPage.allows(auth))
        XCTAssertFalse(SchoolPage.allows(auth, forImport: true))
        for url in ["http://jw.gdcp.edu.cn", "https://jw.gdcp.edu.cn.invalid", "https://jw.gdcp.edu.cn:444/",
                    "https://user@jw.gdcp.edu.cn/", "file:///tmp/blank"] {
            XCTAssertFalse(SchoolPage.allows(URL(string: url)))
        }
    }

    @MainActor
    func testWebKitReadsSyntheticScheduleWithMixedWeeks() async throws {
        let html = """
        <select id="xnxq01id"><option selected>2026-2027-1</option></select>
        <table id="timetable"><tr><td><div class="kbcontent" id="demo-2-1">
        <font>模拟语言</font><font title="教师">教师甲</font>
        <font title="周次">1-4单周,6-8双周[03-04节]</font><font title="教室">示例楼</font>
        </div></td></tr></table>
        """
        let config = WKWebViewConfiguration()
        config.websiteDataStore = .nonPersistent()
        let web = WKWebView(frame: .zero, configuration: config)
        web.loadHTMLString(html, baseURL: SchoolPage.home)
        for _ in 0..<200 {
            try await Task.sleep(nanoseconds: 50_000_000)
            if !web.isLoading && web.url != nil { break }
        }
        let result = try await SchoolPage.read(web)
        let row = try XCTUnwrap(result.applying(to: Schedule()).imported.first)
        XCTAssertEqual(row.name, "模拟语言")
        XCTAssertEqual(row.day, 2)
        XCTAssertEqual(row.weeks, [1,3,6,8])
        XCTAssertEqual(row.time(.qingyuan), "10:10–11:35")
    }
}
