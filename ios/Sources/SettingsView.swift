import SwiftUI
import UniformTypeIdentifiers

struct CampusPicker: View {
    @EnvironmentObject private var store: ScheduleStore
    @State private var error: AlertMessage?

    var body: some View {
        Picker("上课校区", selection: Binding(get: { store.schedule.campus }, set: { campus in
            var updated = store.schedule
            updated.campus = campus
            do { try store.save(updated) } catch { self.error = AlertMessage(error) }
        })) {
            ForEach(Campus.allCases, id: \.self) { campus in Text(campus.name).tag(campus) }
        }
        .disabled(store.loadFailed)
        .problem($error)
    }
}

struct SettingsView: View {
    @Environment(\.dismiss) private var dismiss
    @EnvironmentObject private var store: ScheduleStore
    @State private var exporting = false
    @State private var document: BackupDocument?
    @State private var error: AlertMessage?

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    CampusPicker()
                    LabeledContent("教学学期", value: "2026–2027 · 第一学期")
                    LabeledContent("教务课程", value: "\(store.schedule.imported.count) 个时段")
                    if !store.schedule.imported.isEmpty {
                        Toggle("显示教务课程", isOn: Binding(get: { store.schedule.active }, set: { active in
                            var next = store.schedule
                            next.active = active
                            do { try store.save(next) } catch { self.error = AlertMessage(error) }
                        }))
                    }
                } footer: {
                    Text("校区会影响部分教室第 3、4 节的起止时间。")
                }
                Section {
                    ImportActions()
                    Button {
                        do {
                            document = try BackupDocument(data: Transfer.encode(store.schedule))
                            exporting = true
                        } catch { self.error = AlertMessage(error) }
                    } label: { Label("导出课表备份", systemImage: "square.and.arrow.up") }
                    .disabled(store.loadFailed)
                    .accessibilityIdentifier("exportBackup")
                } header: {
                    Text("导入与备份")
                } footer: {
                    Text("备份含上课地点、教师、教务课表及自建课程，不含登录信息。请保存在安全的位置。")
                }
                if !store.schedule.custom.isEmpty {
                    Section("自建课程") {
                        ForEach(store.schedule.custom) { item in
                            NavigationLink {
                                CourseDetail(courses: [item])
                            } label: {
                                VStack(alignment: .leading, spacing: 5) {
                                    Text(item.name)
                                    Text(Term.weekdays[item.day - 1] + " · " + item.periods + " · " + item.weekText)
                                        .font(.footnote).foregroundStyle(.secondary)
                                }
                            }
                        }
                    }
                }
                Section {
                    LabeledContent("个人课表", value: "iOS " + (Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? ""))
                    Link("项目与安装说明", destination: URL(string: "https://github.com/baihuanxi552-design/GDCP-Class-Timetable#ios")!)
                } footer: {
                    Text("本应用由个人开发，课程安排以学校教务系统为准。登录只在学校网页进行，关闭登录页面后不保留会话。")
                }
            }
            .navigationTitle("设置")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .confirmationAction) { Button("完成") { dismiss() } } }
            .fileExporter(isPresented: $exporting, document: document, contentType: .json,
                          defaultFilename: "广交个人课表-\(Term.id)") { result in
                document = nil
                if case let .failure(failure) = result { error = AlertMessage(failure) }
            }
            .problem($error)
        }
    }
}

struct ImportActions: View {
    @EnvironmentObject private var store: ScheduleStore
    @State private var selecting = false
    @State private var browsing = false
    @State private var pending: Transfer?
    @State private var reviewing = false
    @State private var error: AlertMessage?

    var body: some View {
        Group {
            if !store.loadFailed {
                Button { browsing = true } label: {
                    Label("登录教务系统导入", systemImage: "globe.asia.australia")
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)
                .accessibilityIdentifier("openSchool")
                .sheet(isPresented: $browsing, onDismiss: { reviewing = pending != nil }) {
                    SchoolBrowser { result in pending = result; browsing = false }
                }
            }
            Button { selecting = true } label: {
                Label("从文件导入或恢复", systemImage: "folder").frame(maxWidth: .infinity)
            }
            .accessibilityIdentifier("importFile")
            .fileImporter(isPresented: $selecting, allowedContentTypes: [.json]) { result in
                do {
                    let data = try Transfer.read(result.get())
                    if case .personal = data, store.loadFailed {
                        throw ScheduleError("原文件无法读取，请选择完整备份恢复。")
                    }
                    pending = data
                    reviewing = true
                } catch { self.error = AlertMessage(error) }
            }
            .sheet(isPresented: $reviewing, onDismiss: { pending = nil }) {
                if let pending { TransferPreview(transfer: pending) }
            }
            .problem($error)
        }
    }
}

private struct TransferPreview: View {
    @Environment(\.dismiss) var dismiss
    @EnvironmentObject var store: ScheduleStore
    @State private var error: AlertMessage?
    let transfer: Transfer

    var body: some View {
        let next = transfer.applying(to: store.schedule)
        let replacing: Bool = { if case .backup = transfer { return true }; return false }()
        let rows = next.imported + (replacing ? next.custom : [])
        NavigationStack {
            List {
                Section {
                    LabeledContent("校区", value: next.campus.name)
                    LabeledContent("教务课表", value: "\(next.imported.count) 个时段")
                    LabeledContent("自建课", value: "\(next.custom.count) 个时段")
                    Text(replacing ? "确认后会替换当前校区、教务课表和全部自建课程。取消可保留原数据。" :
                            "确认后会更新教务课程，并保留已有的自建课。")
                        .foregroundColor(replacing ? .orange : .secondary)
                }
                Section("课程预览") {
                    ForEach(rows) { course in
                        VStack(alignment: .leading, spacing: 4) {
                            Text(course.name).font(.headline)
                            Text([Term.weekdays[course.day - 1], course.time(next.campus), course.room, course.weekText]
                                .filter { !$0.isEmpty }.joined(separator: " · ")).font(.footnote)
                        }
                    }
                }
            }
            .navigationTitle(replacing ? "恢复备份" : "导入个人课表")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("取消") { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button(replacing ? "确认恢复" : "确认导入") {
                        do { try store.save(next, recovering: replacing); dismiss() }
                        catch { self.error = AlertMessage(error) }
                    }
                }
            }
            .problem($error)
        }
    }
}
