import SwiftUI

private struct CourseColor: ViewModifier {
    @Environment(\.colorScheme) var scheme
    let slot: Int
    let radius: CGFloat

    func body(content: Content) -> some View {
        // Alternate hue, saturation and brightness as the course count grows.
        let hue = (0.62 + Double(slot) * 0.61803398875).truncatingRemainder(dividingBy: 1)
        let dark = scheme == .dark
        let saturation = (dark ? 0.49 : 0.16) + Double(slot % 4) * 0.035
        let brightness = (dark ? 0.30 : 0.99) + Double((slot / 4) % 4) * (dark ? 0.035 : -0.025)
        content
            .foregroundColor(Color(hue: hue, saturation: dark ? 0.12 : 0.69, brightness: dark ? 1 : 0.32))
            .background(Color(hue: hue, saturation: saturation, brightness: brightness),
                        in: RoundedRectangle(cornerRadius: radius, style: .continuous))
    }
}

extension View {
    func courseColor(_ slot: Int, radius: CGFloat) -> some View {
        modifier(CourseColor(slot: slot, radius: radius))
    }
}

struct CourseBlock: Identifiable {
    let first: Int
    var last: Int
    var rows: [Course]
    var id: Int { first }

    // Overlapping rows share a tappable block. Its detail lists every course.
    static func layout(_ courses: [Course]) -> [CourseBlock] {
        var blocks: [CourseBlock] = []
        for row in courses.sorted(by: { $0.first < $1.first }) {
            if let previous = blocks.last, row.first <= previous.last {
                let lastIndex = blocks.count - 1
                blocks[lastIndex].last = max(row.last, previous.last)
                blocks[lastIndex].rows.append(row)
            } else {
                blocks.append(CourseBlock(first: row.first, last: row.last, rows: [row]))
            }
        }
        return blocks
    }
}

struct WeekView: View {
    @EnvironmentObject private var store: ScheduleStore
    @ScaledMetric private var row: CGFloat = 72
    @ScaledMetric private var minimumWidth: CGFloat = 45
    let week: Int
    let day: Int
    let choose: (Int) -> Void
    private let gutter: CGFloat = 43

    var body: some View {
        GeometryReader { geo in
            let width = max(minimumWidth, (geo.size.width - gutter - 12) / 7)
            ScrollView([.vertical, .horizontal]) {
                LazyVStack(alignment: .leading, spacing: 0, pinnedViews: [.sectionHeaders]) {
                    Section {
                        HStack(alignment: .top, spacing: 0) {
                            VStack(spacing: 0) {
                                ForEach(0..<12, id: \.self) { i in
                                    VStack(spacing: 3) {
                                        Text(Term.starts[i]).foregroundStyle(.secondary)
                                        Text("\(i + 1)").font(.subheadline.bold())
                                        Text(Term.ends[i]).foregroundStyle(.secondary)
                                    }
                                    .font(.system(size: 10).monospacedDigit())
                                    .frame(width: gutter, height: row)
                                }
                            }
                            ForEach(1...7, id: \.self) { d in
                                column(day: d, width: width)
                            }
                        }
                    } header: {
                        HStack(spacing: 0) {
                            Text("节次").font(.caption2).frame(width: gutter)
                            ForEach(1...7, id: \.self) { d in
                                Button { choose(d) } label: {
                                    VStack(spacing: 3) {
                                        Text(Term.weekdays[d - 1]).font(.caption.bold())
                                        Text(Term.label(Term.date(week: week, day: d), compact: true))
                                            .font(.caption2)
                                    }
                                    .frame(width: width).padding(.vertical, 7)
                                    .foregroundColor(d == day ? .white : .primary)
                                    .background(d == day ? Color.accentColor : .clear, in: RoundedRectangle(cornerRadius: 11))
                                }.accessibilityIdentifier("weekday-\(d)")
                            }
                        }
                        .padding(.vertical, 4)
                        .background(Color(uiColor: .systemGroupedBackground))
                    }
                }
                .padding(.horizontal, 6)
                .padding(.bottom, 16)
            }.id(week)
        }
    }

    private func column(day: Int, width: CGFloat) -> some View {
        let items = store.schedule.classes(week: week, day: day)
        return ZStack(alignment: .topLeading) {
            VStack(spacing: 0) {
                ForEach(0..<12, id: \.self) { _ in
                    Rectangle().stroke(Color.secondary.opacity(0.13), lineWidth: 0.5)
                        .frame(width: width, height: row)
                }
            }
            ForEach(CourseBlock.layout(items)) { block in
                let course = block.rows[0]
                NavigationLink {
                    CourseDetail(courses: block.rows)
                } label: {
                    VStack(spacing: 3) {
                        Text(course.name).font(.caption.weight(.semibold))
                            .lineLimit(block.last == block.first ? 2 : 5)
                        if block.rows.count > 1 {
                            Text("共 \(block.rows.count) 门").font(.caption2.bold())
                        } else if !course.room.isEmpty {
                            Text(course.room).font(.caption2).lineLimit(2)
                        }
                    }
                    .multilineTextAlignment(.center)
                    .minimumScaleFactor(0.8)
                    .padding(.horizontal, 3)
                    .frame(width: width - 3, height: CGFloat(block.last - block.first + 1) * row - 4)
                    .clipped()
                    .courseColor(store.colors[course.name] ?? 0, radius: 9)
                }
                .buttonStyle(.plain)
                .accessibilityLabel(block.rows.map { "\($0.name) \($0.time(store.schedule.campus))" }.joined(separator: "、"))
                .offset(x: 1.5, y: CGFloat(block.first - 1) * row + 2)
            }
        }
    }
}
