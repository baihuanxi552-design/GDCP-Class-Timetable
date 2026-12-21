import SwiftUI
import UniformTypeIdentifiers

@main
struct TimetableApp: App {
    @StateObject private var store = ScheduleStore()

    var body: some Scene {
        WindowGroup {
            TimetableView()
                .environmentObject(store)
                .tint(Color(red: 0.20, green: 0.43, blue: 0.89))
        }
    }
}

struct BackupDocument: FileDocument {
    static let readableContentTypes = [UTType.json]
    var data: Data

    init(data: Data) { self.data = data }
    init(configuration: ReadConfiguration) throws {
        guard let bytes = configuration.file.regularFileContents else { throw CocoaError(.fileReadCorruptFile) }
        data = bytes
    }

    func fileWrapper(configuration: WriteConfiguration) throws -> FileWrapper {
        FileWrapper(regularFileWithContents: data)
    }
}

@MainActor
final class ScheduleStore: ObservableObject {
    @Published private(set) var schedule = Schedule()
    @Published private(set) var loadFailed = false
    @Published private(set) var colors: [String: Int] = [:]
    private let file: URL

    init(folder: URL = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask)[0]) {
        file = folder.appendingPathComponent("PersonalTimetable/schedule.json")
        guard FileManager.default.fileExists(atPath: file.path) else { return }
        do {
            guard case .backup(let saved) = try Transfer.read(file) else { throw CocoaError(.fileReadCorruptFile) }
            schedule = saved
            colors = saved.slots
        } catch {
            loadFailed = true
        }
    }

    // Replace persistent state first. Failed writes must never change the visible timetable.
    func save(_ next: Schedule, recovering: Bool = false) throws {
        guard !loadFailed || recovering else { throw ScheduleError("本地文件读取失败，请先从备份恢复。") }
        let data = try Transfer.encode(next)
        var dir = file.deletingLastPathComponent()
        try FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        var flags = URLResourceValues()
        flags.isExcludedFromBackup = true
        try dir.setResourceValues(flags)
        try data.write(to: file, options: [.atomic, .completeFileProtectionUntilFirstUserAuthentication])
        schedule = next
        colors = next.slots
        loadFailed = false
    }

    func edit(_ course: Course) throws {
        let item = try course.validated(newEntry: true)
        var next = schedule
        if let index = next.custom.firstIndex(where: { $0.id == item.id }) {
            next.custom[index] = item
        } else {
            guard next.custom.count < 10000 else { throw ScheduleError("自建课程已达数量上限。") }
            next.custom.append(item)
        }
        try save(next)
    }

    func delete(_ course: Course) throws {
        var next = schedule
        next.custom.removeAll { $0.id == course.id }
        try save(next)
    }
}

struct AlertMessage: Identifiable {
    let id = UUID()
    let text: String
    init(_ error: Error) { text = error.localizedDescription }
}

extension View {
    func problem(_ message: Binding<AlertMessage?>) -> some View {
        alert(item: message) { item in
            Alert(title: Text("操作未完成"), message: Text(item.text), dismissButton: .default(Text("知道了")))
        }
    }
}
