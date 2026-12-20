import SwiftUI
import TimetableControls

private struct MiuixTabs: UIViewControllerRepresentable {
    let weeks: Bool
    @Binding var index: Int

    func makeCoordinator() -> TimetableTabs {
        TimetableTabs(weeks: weeks) { value in
            index = value.intValue
        }
    }

    func makeUIViewController(context: Context) -> UIViewController {
        context.coordinator.selected = Int32(index)
        return context.coordinator.controller()
    }

    func updateUIViewController(_ controller: UIViewController, context: Context) {
        context.coordinator.selected = Int32(index)
    }
}

struct TimetableView: View {
    @EnvironmentObject private var store: ScheduleStore
    @State private var selection: Int?
    @State private var weekly = false
    @State private var settings = false
    @State private var adding = false

    var body: some View {
        NavigationStack {
            TimelineView(.everyMinute) { tick in
                let today = Term.offset(tick.date)
                let offset = selection ?? min(139, max(0, today))
                let week = offset / 7 + 1
                let day = offset % 7 + 1
                VStack(spacing: 0) {
                    if store.schedule.courses.isEmpty {
                        StartView(adding: $adding)
                    } else {
                        header(week: week, day: day, today: today)
                        if weekly {
                            WeekView(week: week, day: day) { weekday in
                                selection = (week - 1) * 7 + weekday - 1
                                weekly = false
                            }
                        } else {
                            DayView(week: week, day: day, now: tick.date, selection: $selection)
                        }
                    }
                }
                .sheet(isPresented: $adding) {
                    CourseEditor(course: Course(day: day), existing: false)
                }
            }
            .background(Color(uiColor: .systemGroupedBackground))
            .navigationTitle("个人课表")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .navigationBarLeading) {
                    Button { settings = true } label: { Label("设置", systemImage: "gearshape") }
                        .accessibilityIdentifier("settings")
                }
                ToolbarItem(placement: .navigationBarTrailing) {
                    Button { adding = true } label: { Label("添加课程", systemImage: "plus.circle.fill") }
                        .font(.title3)
                        .disabled(store.loadFailed)
                        .accessibilityIdentifier("newCourse")
                }
            }
            .sheet(isPresented: $settings) { SettingsView() }
        }
    }

    private func header(week: Int, day: Int, today: Int) -> some View {
        VStack(spacing: 5) {
            MiuixTabs(weeks: false, index: Binding(
                get: { weekly ? 1 : 0 },
                set: { weekly = $0 == 1 }
            ))
            .frame(height: 46)
            MiuixTabs(weeks: true, index: Binding(
                get: { week - 1 },
                set: { selection = $0 * 7 + (selection ?? min(139, max(0, Term.offset(Date())))) % 7 }
            ))
            .frame(height: 46)
            HStack(spacing: 8) {
                Button { selection = (week - 2) * 7 + day - 1 } label: {
                    Label("上周", systemImage: "chevron.left")
                }.disabled(week == 1)
                Spacer()
                Text("第 \(week) 周").accessibilityIdentifier("activeWeek")
                Text(store.schedule.campus.name)
                Text("·")
                Text(Term.label(Term.date(week: week, day: 1), compact: true) + " – " +
                     Term.label(Term.date(week: week, day: 7), compact: true))
                Spacer()
                Button { selection = week * 7 + day - 1 } label: {
                    Label("下周", systemImage: "chevron.right")
                }.disabled(week == 20)
            }
            .labelStyle(.iconOnly)
            .font(.subheadline.weight(.medium))
            .foregroundStyle(.secondary)
            if !(0..<140).contains(today) {
                Text("当前在学期外，正在浏览 2026–2027 学年第一学期。")
                    .font(.footnote).foregroundStyle(.secondary)
            } else if selection != nil && (week - 1) * 7 + day - 1 != today {
                Button("回到今天") { selection = nil }.font(.subheadline)
            }
        }
        .padding(.horizontal)
        .padding(.vertical, 10)
    }
}

private struct StartView: View {
    @EnvironmentObject var store: ScheduleStore
    @Binding var adding: Bool

    var body: some View {
        ScrollView {
            VStack(spacing: 20) {
                Image(systemName: "calendar")
                    .font(.system(size: 42, weight: .medium))
                    .foregroundStyle(.white)
                    .frame(width: 84, height: 84)
                    .background(.blue.gradient, in: RoundedRectangle(cornerRadius: 23))
                VStack(spacing: 9) {
                    Text(store.loadFailed ? "课表暂时无法读取" : "从第一节课开始")
                        .font(.title.bold())
                    Text(store.loadFailed ? "原文件已保留。请关闭应用后重试，或从完整备份恢复。" : "广东交通职业技术学院\n2026–2027 学年第一学期")
                        .foregroundStyle(.secondary).font(.subheadline)
                }.multilineTextAlignment(.center)
                if !store.loadFailed { CampusPicker() }
                VStack(spacing: 12) {
                    ImportActions()
                    if !store.loadFailed {
                        Button { adding = true } label: {
                            Label("手动添加课程", systemImage: "plus")
                                .frame(maxWidth: .infinity)
                        }
                    }
                }
                .buttonStyle(.bordered)
                .controlSize(.large)
                .frame(maxWidth: 380)
                Text("课程保存在本机。换设备或卸载前，请先在设置中导出备份。")
                    .font(.footnote).foregroundStyle(.secondary)
                    .multilineTextAlignment(.center)
            }
            .padding(.horizontal, 28)
            .padding(.vertical, 46)
            .frame(maxWidth: .infinity)
        }
    }
}

private struct DayView: View {
    @EnvironmentObject var store: ScheduleStore
    let week: Int
    let day: Int
    let now: Date
    @Binding var selection: Int?

    var body: some View {
        let schedule = store.schedule
        let offset = (week - 1) * 7 + day - 1
        let today = Term.offset(now)
        let items = schedule.classes(week: week, day: day)
        let clock = Term.clock(now)
        let upcoming = items.first { $0.end(schedule.campus) > clock }
        ScrollView {
            LazyVStack(spacing: 12) {
                HStack(spacing: 3) {
                    ForEach(1...7, id: \.self) { d in
                        let index = (week - 1) * 7 + d - 1
                        let selected = d == day
                        Button { selection = index == today ? nil : index } label: {
                            VStack(spacing: 7) {
                                Text(Term.weekdays[d - 1]).font(.caption)
                                Text("\(Term.calendar.component(.day, from: Term.date(week: week, day: d)))")
                                    .font(.headline)
                                Circle().frame(width: 4, height: 4)
                                    .opacity(schedule.classes(week: week, day: d).isEmpty ? 0 : 1)
                            }
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 10)
                            .foregroundColor(selected ? .white : (index == today ? .accentColor : .primary))
                            .background(selected ? Color.accentColor : .clear, in: RoundedRectangle(cornerRadius: 15))
                        }.accessibilityIdentifier("day-\(d)")
                    }
                }
                .padding(5)
                .background(Color(uiColor: .secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 19))
                HStack {
                    Text(Term.label(Term.date(week: week, day: day)) + " · " + Term.weekdays[day - 1])
                        .font(.headline)
                    Spacer()
                    Text("\(items.count) 个上课时段").font(.subheadline).foregroundStyle(.secondary)
                }.padding(.top, 10)
                if items.isEmpty || (offset == today && upcoming == nil) {
                    VStack(alignment: .leading, spacing: 12) {
                        Label(items.isEmpty ? (day >= 6 ? "周末，今天没课" : "这天没有课") : "今天的课上完啦",
                              systemImage: items.isEmpty ? "sun.max.fill" : "checkmark.circle.fill")
                            .font(.title3.bold())
                        if let next = schedule.nextDay(after: offset),
                           let first = schedule.classes(week: next / 7 + 1, day: next % 7 + 1).first {
                            Button { selection = next } label: {
                                Text("下次上课 · \(Term.label(Term.date(week: next / 7 + 1, day: next % 7 + 1))) \(first.start(schedule.campus))\n\(first.name) ›")
                                    .multilineTextAlignment(.leading)
                            }
                        } else {
                            Text("本学期之后没有排课。").foregroundStyle(.secondary)
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading).padding(20)
                    .background(Color(uiColor: .secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 20))
                }
                ForEach(items) { course in
                    NavigationLink {
                        CourseDetail(courses: [course])
                    } label: {
                        VStack(alignment: .leading, spacing: 8) {
                            HStack {
                                Text(course.time(schedule.campus)).font(.headline.monospacedDigit())
                                Spacer()
                                if offset == today && upcoming?.id == course.id {
                                    Text(clock >= course.start(schedule.campus) ? "正在上课" : "接下来")
                                        .font(.caption.bold()).padding(.horizontal, 9).padding(.vertical, 5)
                                        .background(.thinMaterial, in: Capsule())
                                }
                                Image(systemName: "chevron.right").font(.caption.bold())
                            }
                            Text(course.name).font(.title3.bold())
                            Text([course.periods, course.room, course.teacher].filter { !$0.isEmpty }.joined(separator: "  ·  "))
                                .font(.subheadline)
                        }
                        .multilineTextAlignment(.leading)
                        .padding(18)
                        .courseColor(store.colors[course.name] ?? 0, radius: 19)
                    }.buttonStyle(.plain).accessibilityIdentifier("dayCard")
                }
            }
            .padding(.horizontal).padding(.bottom, 28)
        }
    }
}
