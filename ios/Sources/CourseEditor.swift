import SwiftUI

struct CourseDetail: View {
    @Environment(\.dismiss) private var dismiss
    @EnvironmentObject private var store: ScheduleStore
    @State private var editing: Course?
    @State private var deleting: Course?
    @State private var error: AlertMessage?
    let courses: [Course]

    var body: some View {
        List {
            ForEach(courses) { original in
                let custom = store.schedule.custom.first { $0.id == original.id }
                let item = custom ?? original
                Section {
                    VStack(alignment: .leading, spacing: 9) {
                        Text(item.name).font(.title2.bold())
                        Text(Term.weekdays[item.day - 1] + " · " + item.periods)
                        Text(item.time(store.schedule.campus)).font(.headline.monospacedDigit())
                    }
                    .padding(.vertical, 8)
                    LabeledContent("周次", value: item.weekText)
                    LabeledContent("教室", value: item.room.isEmpty ? "未填写" : item.room)
                    LabeledContent("教师", value: item.teacher.isEmpty ? "未填写" : item.teacher)
                    if custom != nil {
                        Button("编辑课程") { editing = item }.accessibilityIdentifier("editCourse")
                        Button("删除课程", role: .destructive) { deleting = item }
                            .accessibilityIdentifier("deleteCourse")
                    }
                } header: {
                    Text(custom == nil ? "教务课程" : "自建课程")
                }
            }
        }
        .navigationTitle("课程详情")
        .navigationBarTitleDisplayMode(.inline)
        .sheet(item: $editing) { CourseEditor(course: $0, existing: true) }
        .confirmationDialog("确定删除这门自建课程的全部周次？",
                            isPresented: Binding(get: { deleting != nil }, set: { if !$0 { deleting = nil } }),
                            titleVisibility: .visible, presenting: deleting) { item in
            Button("删除「\(item.name)」", role: .destructive) {
                do { try store.delete(item); dismiss() } catch { self.error = AlertMessage(error) }
            }
            Button("取消", role: .cancel) {}
        }
        .problem($error)
    }
}

struct CourseEditor: View {
    @Environment(\.dismiss) private var dismiss
    @EnvironmentObject private var store: ScheduleStore
    @State var course: Course
    let existing: Bool
    @State private var error: AlertMessage?
    @State private var conflict: Course?

    var body: some View {
        NavigationStack {
            Form {
                Section("课程信息") {
                    TextField("课程名称", text: $course.name)
                        .accessibilityIdentifier("courseName")
                    TextField("教室（选填）", text: $course.room)
                    TextField("教师（选填）", text: $course.teacher)
                }
                Section {
                    Picker("星期", selection: $course.day) {
                        ForEach(1...7, id: \.self) { Text(Term.weekdays[$0 - 1]).tag($0) }
                    }
                    Picker("开始节次", selection: $course.first) {
                        ForEach(1...12, id: \.self) { Text("第 \($0) 节").tag($0) }
                    }
                    .onChange(of: course.first) { if course.last < $0 { course.last = $0 } }
                    Picker("结束节次", selection: $course.last) {
                        ForEach(course.first...12, id: \.self) { Text("第 \($0) 节").tag($0) }
                    }
                } footer: {
                    Text(store.schedule.campus.name + " · " + course.time(store.schedule.campus))
                }
                Section {
                    HStack {
                        Button("每周") { course.weeks = Array(Term.weeks) }
                        Spacer()
                        Button("单周") { course.weeks = Term.weeks.filter { $0 % 2 == 1 } }
                        Spacer()
                        Button("双周") { course.weeks = Term.weeks.filter { $0 % 2 == 0 } }
                        Spacer()
                        Button("清空") { course.weeks = [] }
                    }.buttonStyle(.borderless)
                    LazyVGrid(columns: [GridItem(.adaptive(minimum: 44))], spacing: 8) {
                        ForEach(1...20, id: \.self) { week in
                            let selected = course.weeks.contains(week)
                            Button {
                                if selected { course.weeks.removeAll { $0 == week } }
                                else { course.weeks.append(week) }
                            } label: {
                                Text("\(week)")
                                    .frame(maxWidth: .infinity, minHeight: 42)
                                    .foregroundColor(selected ? .white : .primary)
                                    .background(selected ? Color.accentColor : Color.secondary.opacity(0.12),
                                                in: RoundedRectangle(cornerRadius: 11))
                            }
                            .buttonStyle(.plain)
                            .accessibilityLabel("第 \(week) 周")
                            .accessibilityAddTraits(selected ? .isSelected : [])
                        }
                    }
                } header: { Text("上课周次") }
            }
            .navigationTitle(existing ? "编辑课程" : "添加课程")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("取消") { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button("保存") { save(check: true) }.accessibilityIdentifier("saveCourse")
                }
            }
            .confirmationDialog("上课时间有重叠", isPresented: Binding(
                get: { conflict != nil }, set: { if !$0 { conflict = nil } }
            ), titleVisibility: .visible, presenting: conflict) { _ in
                Button("仍然保存") { save(check: false) }
                Button("返回修改", role: .cancel) {}
            } message: { other in
                Text("与「\(other.name)」在部分周次同时上课。")
            }
            .problem($error)
        }
    }

    private func save(check: Bool) {
        do {
            let item = try course.validated(newEntry: true)
            if check, let overlap = store.schedule.conflict(for: item) {
                conflict = overlap
                return
            }
            try store.edit(item)
            dismiss()
        } catch { self.error = AlertMessage(error) }
    }
}
