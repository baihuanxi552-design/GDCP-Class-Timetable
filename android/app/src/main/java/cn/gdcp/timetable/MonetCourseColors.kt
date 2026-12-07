package cn.gdcp.timetable

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** 莫奈课程卡片的三段式配色：容器底色、高对比文字色、点缀色条及色槽索引。 */
data class CourseTone(
    val container: Color,
    val onContainer: Color,
    val accent: Color,
    val slotIndex: Int,
)

/** 将 Compose RGB Color 转换为 HSL（H: 0..360, S: 0..1, L: 0..1）。 */
fun rgbToHsl(color: Color): FloatArray {
    val r = color.red.coerceIn(0f, 1f)
    val g = color.green.coerceIn(0f, 1f)
    val b = color.blue.coerceIn(0f, 1f)
    val maxC = max(r, max(g, b))
    val minC = min(r, min(g, b))
    val delta = maxC - minC
    val l = (maxC + minC) * 0.5f

    if (delta < 1e-5f) {
        return floatArrayOf(0f, 0f, l)
    }

    val s = if (l < 0.5f) {
        delta / (maxC + minC)
    } else {
        delta / (2f - maxC - minC)
    }.coerceIn(0f, 1f)

    val rawH = when (maxC) {
        r -> ((g - b) / delta) + (if (g < b) 6f else 0f)
        g -> ((b - r) / delta) + 2f
        else -> ((r - g) / delta) + 4f
    }
    val h = ((rawH * 60f) % 360f + 360f) % 360f
    return floatArrayOf(h, s, l)
}

/** 将 HSL 转换为不透明 Compose Color。 */
fun hslToColor(h: Float, s: Float, l: Float): Color {
    val hue = ((h % 360f) + 360f) % 360f
    val sat = s.coerceIn(0f, 1f)
    val light = l.coerceIn(0f, 1f)

    if (sat < 1e-5f) {
        return Color(light, light, light, 1f)
    }

    val c = (1f - abs(2f * light - 1f)) * sat
    val x = c * (1f - abs((hue / 60f) % 2f - 1f))
    val m = light - c * 0.5f

    val (r1, g1, b1) = when {
        hue < 60f -> Triple(c, x, 0f)
        hue < 120f -> Triple(x, c, 0f)
        hue < 180f -> Triple(0f, c, x)
        hue < 240f -> Triple(0f, x, c)
        hue < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color(
        red = (r1 + m).coerceIn(0f, 1f),
        green = (g1 + m).coerceIn(0f, 1f),
        blue = (b1 + m).coerceIn(0f, 1f),
        alpha = 1f,
    )
}

/**
 * 基于当前主题种子色生成 12 个等距色相的莫奈柔和调色盘。
 * 浅色模式采用柔和马卡龙莫奈容器色 + 同色系深文字；
 * 深色模式采用柔和深莫奈容器色 + 同色系浅文字，并对暖黄/亮绿微调明度保持视觉平衡。
 */
fun monetCoursePalette(seedColor: Color, dark: Boolean): List<CourseTone> {
    val hsl = rgbToHsl(seedColor)
    val seedHue = if (hsl[1] < 0.08f) 215f else hsl[0]
    val slotCount = 12

    return List(slotCount) { idx ->
        val hue = (seedHue + idx * 30f) % 360f
        // 黄绿区人眼感知亮度较高，略微压低亮度并控制饱和度避免刺眼
        val warmLift = when {
            hue in 45f..95f -> -0.02f
            hue in 225f..285f -> 0.015f
            else -> 0f
        }
        val container = if (dark) {
            val s = (0.37f + (if (hue in 45f..95f) -0.03f else 0.02f)).coerceIn(0.32f, 0.42f)
            val l = (0.275f + warmLift * 0.6f).coerceIn(0.25f, 0.30f)
            hslToColor(hue, s, l)
        } else {
            val s = (0.48f + (if (hue in 45f..150f) -0.03f else 0.03f)).coerceIn(0.43f, 0.53f)
            val l = (0.88f + warmLift * 0.4f).coerceIn(0.86f, 0.895f)
            hslToColor(hue, s, l)
        }
        val onContainer = if (dark) {
            hslToColor(hue, 0.56f, 0.90f)
        } else {
            hslToColor(hue, 0.58f, 0.23f)
        }
        val accent = if (dark) {
            hslToColor(hue, 0.58f, 0.66f)
        } else {
            hslToColor(hue, 0.56f, 0.48f)
        }
        CourseTone(
            container = container,
            onContainer = onContainer,
            accent = accent,
            slotIndex = idx,
        )
    }
}

private fun circularSlotDistance(a: Int, b: Int, slotCount: Int): Int {
    val diff = abs(a - b)
    return min(diff, slotCount - diff)
}

/**
 * 为整张课表的每门不同课程分配莫奈色槽：
 * 1. 同名课程全周统一颜色；
 * 2. 课程总数 <= slotCount 时，每门课独一无二绝不撞色；
 * 3. 构建全学期 1..20 周课程空间邻接图，优先最大化上下/左右紧邻课程的色环距离。
 */
fun assignCourseColorSlots(
    courses: Array<ScheduleData.Course>,
    slotCount: Int = 12,
): Map<String, Int> {
    if (courses.isEmpty() || slotCount <= 0) return emptyMap()

    val courseNames = courses.asSequence()
        .map { it.name.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
        .sorted()
        .toList()
    if (courseNames.isEmpty()) return emptyMap()

    val adjacency = mutableMapOf<String, MutableMap<String, Int>>().apply {
        courseNames.forEach { put(it, mutableMapOf()) }
    }
    val strongNeighbors = mutableMapOf<String, MutableSet<String>>().apply {
        courseNames.forEach { put(it, mutableSetOf()) }
    }

    fun addEdge(a: String, b: String, weight: Int, strong: Boolean) {
        if (a == b) return
        val mapA = adjacency[a] ?: return
        val mapB = adjacency[b] ?: return
        mapA[b] = (mapA[b] ?: 0) + weight
        mapB[a] = (mapB[a] ?: 0) + weight
        if (strong) {
            strongNeighbors[a]?.add(b)
            strongNeighbors[b]?.add(a)
        }
    }

    for (week in 1..20) {
        val active = courses.filter { it.inWeek(week) && it.name.trim().isNotEmpty() }
        for (i in active.indices) {
            val a = active[i]
            val nameA = a.name.trim()
            for (j in i + 1 until active.size) {
                val b = active[j]
                val nameB = b.name.trim()
                if (nameA == nameB) continue

                val dayDiff = abs(a.day - b.day)
                when {
                    // 同天且节次紧邻或重叠
                    dayDiff == 0 && a.first <= b.last + 1 && b.first <= a.last + 1 -> {
                        addEdge(nameA, nameB, weight = 3, strong = true)
                    }
                    // 相邻天且同一时段左右紧挨
                    dayDiff == 1 && a.first <= b.last && b.first <= a.last -> {
                        addEdge(nameA, nameB, weight = 3, strong = true)
                    }
                    // 相邻天且节次斜角紧邻
                    dayDiff == 1 && (a.first == b.last + 1 || b.first == a.last + 1) -> {
                        addEdge(nameA, nameB, weight = 1, strong = false)
                    }
                }
            }
        }
    }

    // 邻接度高的核心课程优先着色，保证其与所有紧邻课程拉满色相差异
    val orderedNames = courseNames.sortedWith(
        compareByDescending<String> { name -> adjacency[name]?.values?.sum() ?: 0 }
            .thenByDescending { name -> strongNeighbors[name]?.size ?: 0 }
            .thenBy { it },
    )

    val assigned = mutableMapOf<String, Int>()
    val slotUsage = IntArray(slotCount)

    for (name in orderedNames) {
        val neighbors = adjacency[name].orEmpty()
        val strongSet = strongNeighbors[name].orEmpty()

        val coloredNeighbors = neighbors.keys.mapNotNull { n -> assigned[n]?.let { n to it } }
        val coloredStrong = strongSet.mapNotNull { n -> assigned[n]?.let { n to it } }

        val minUsage = slotUsage.minOrNull() ?: 0
        var bestSlot = 0
        var bestScore: List<Int>? = null

        // 若存在未与强邻居撞色的最小使用次数槽位，优先从其中挑选，保证 <=12 门课零重复
        val preferredSlots = (0 until slotCount).filter { slot ->
            slotUsage[slot] == minUsage && coloredStrong.none { (_, nSlot) -> nSlot == slot }
        }.ifEmpty {
            (0 until slotCount).filter { slot ->
                coloredStrong.none { (_, nSlot) -> nSlot == slot }
            }
        }.ifEmpty {
            (0 until slotCount).toList()
        }

        for (slot in preferredSlots) {
            val minStrongDist = if (coloredStrong.isEmpty()) {
                slotCount
            } else {
                coloredStrong.minOf { (_, nSlot) -> circularSlotDistance(slot, nSlot, slotCount) }
            }
            val minAnyDist = if (coloredNeighbors.isEmpty()) {
                slotCount
            } else {
                coloredNeighbors.minOf { (_, nSlot) -> circularSlotDistance(slot, nSlot, slotCount) }
            }
            val weightedDistSum = coloredNeighbors.sumOf { (nName, nSlot) ->
                val w = neighbors[nName] ?: 1
                circularSlotDistance(slot, nSlot, slotCount) * w
            }
            val minGlobalDist = if (assigned.isEmpty()) {
                slotCount
            } else {
                assigned.values.minOf { usedSlot -> circularSlotDistance(slot, usedSlot, slotCount) }
            }

            // 按关键度由高到低比对：强邻居最小距离 -> 所有邻居最小距离 -> 加权距离总和 -> 与已用槽位的最大间隔 -> 均衡微扰
            val score = listOf(
                minStrongDist,
                minAnyDist,
                weightedDistSum,
                minGlobalDist,
                -slotUsage[slot],
                -((slot * 7) % slotCount),
            )
            if (bestScore == null || compareScore(score, bestScore) > 0) {
                bestScore = score
                bestSlot = slot
            }
        }

        assigned[name] = bestSlot
        slotUsage[bestSlot]++
    }

    return assigned
}

private fun compareScore(a: List<Int>, b: List<Int>): Int {
    for (i in a.indices) {
        if (a[i] != b[i]) return a[i].compareTo(b[i])
    }
    return 0
}

/** 回退取色，当新课未进入预计算映射时确保仍能从莫奈调色盘取到稳定色调。 */
fun fallbackCourseTone(name: String, palette: List<CourseTone>): CourseTone {
    val idx = ((name.trim().hashCode() ushr 1) % palette.size + palette.size) % palette.size
    return palette[idx]
}

/** 在 Compose 中按当前课表与主题色缓存每门课的莫奈色调映射。 */
@Composable
fun rememberCourseColorMap(
    courses: Array<ScheduleData.Course>,
    seedColor: Color,
    dark: Boolean,
): Map<String, CourseTone> {
    val palette = remember(seedColor, dark) { monetCoursePalette(seedColor, dark) }
    val slotMap = remember(courses) { assignCourseColorSlots(courses, palette.size) }
    return remember(palette, slotMap) {
        slotMap.mapValues { (_, slot) -> palette[slot % palette.size] }
    }
}
