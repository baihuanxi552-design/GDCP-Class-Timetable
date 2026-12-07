package cn.gdcp.timetable

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.min

class CourseColorAssignmentTest {
    private fun circularDist(a: Int, b: Int, total: Int = 12): Int {
        val diff = abs(a - b)
        return min(diff, total - diff)
    }

    @Test
    fun sevenAdjacentCoursesGetDistinctAndWellSeparatedSlots() {
        val allWeeks = (1..18).toList().toIntArray()
        val courses = arrayOf(
            ScheduleData.Course("电工电子技术", "林邦怀", "创新209", 2, 1, 2, allWeeks),
            ScheduleData.Course("综合英语", "邓红红", "立业307", 1, 3, 4, allWeeks),
            ScheduleData.Course("思想道德与法治", "龙凤青", "明德206", 2, 3, 4, allWeeks),
            ScheduleData.Course("电工电子技术", "林邦怀", "创新209", 3, 3, 4, allWeeks),
            ScheduleData.Course("综合英语", "邓红红", "立业406", 2, 5, 6, allWeeks),
            ScheduleData.Course("C++程序设计", "汪长泉", "融创B506", 5, 5, 6, allWeeks),
            ScheduleData.Course("军事理论", "张丽芬", "创新207", 1, 7, 8, allWeeks),
            ScheduleData.Course("军事理论", "张丽芬", "创新207", 2, 7, 8, allWeeks),
            ScheduleData.Course("大学体育", "李霞", "操场1", 1, 9, 10, allWeeks),
            ScheduleData.Course("工程制图与CAD", "陈正林", "融新D502", 3, 9, 10, allWeeks),
            ScheduleData.Course("工程制图与CAD", "陈正林", "融新B301", 4, 9, 10, allWeeks),
            ScheduleData.Course("工程制图与CAD", "陈正林", "融新B301", 3, 11, 12, allWeeks),
            ScheduleData.Course("C++程序设计", "汪长泉", "融创C506", 5, 11, 12, allWeeks),
        )

        val slots = assignCourseColorSlots(courses, 12)
        // 共有 7 门不同课程，色槽必须全部唯一
        assertEquals(7, slots.size)
        assertEquals(7, slots.values.distinct().size)

        // 检查典型上下/左右相邻的课程对色相距离 >= 2（>= 60 度）
        val adjacentPairs = listOf(
            "综合英语" to "思想道德与法治",
            "思想道德与法治" to "电工电子技术",
            "思想道德与法治" to "综合英语",
            "综合英语" to "军事理论",
            "军事理论" to "大学体育",
            "电工电子技术" to "思想道德与法治",
        )
        for ((a, b) in adjacentPairs) {
            val sa = slots.getValue(a)
            val sb = slots.getValue(b)
            assertTrue("相邻课程 $a($sa) 与 $b($sb) 颜色过近", circularDist(sa, sb) >= 2)
        }
    }

    @Test
    fun moreThanTwelveCoursesAvoidImmediateNeighborCollisionsAndStayDeterministic() {
        val weeks = intArrayOf(1)
        val courses = (1..15).map { idx ->
            val day = ((idx - 1) % 5) + 1
            val block = ((idx - 1) / 5) * 2 + 1
            ScheduleData.Course("课程$idx", "教师$idx", "教室$idx", day, block, block + 1, weeks)
        }.toTypedArray()

        val slotsA = assignCourseColorSlots(courses, 12)
        val slotsB = assignCourseColorSlots(courses, 12)
        assertEquals(slotsA, slotsB)
        assertEquals(15, slotsA.size)

        // 所有上下或左右直接相邻的课程不得撞色
        for (i in courses.indices) {
            for (j in i + 1 until courses.size) {
                val a = courses[i]
                val b = courses[j]
                val dayDiff = abs(a.day - b.day)
                val isStrongNeighbor = (dayDiff == 0 && a.first <= b.last + 1 && b.first <= a.last + 1) ||
                    (dayDiff == 1 && a.first <= b.last && b.first <= a.last)
                if (isStrongNeighbor) {
                    assertNotEquals(
                        "强相邻课程 ${a.name} 与 ${b.name} 不应撞色",
                        slotsA.getValue(a.name),
                        slotsA.getValue(b.name),
                    )
                }
            }
        }
    }

    @Test
    fun monetPaletteGeneratesHighContrastTonesInLightAndDarkModes() {
        val seed = Color(0xFF3482FF)
        val lightPalette = monetCoursePalette(seed, dark = false)
        val darkPalette = monetCoursePalette(seed, dark = true)

        assertEquals(12, lightPalette.size)
        assertEquals(12, darkPalette.size)

        lightPalette.forEachIndexed { idx, tone ->
            assertEquals(idx, tone.slotIndex)
            val diff = abs(tone.container.luminance() - tone.onContainer.luminance())
            assertTrue("浅色模式槽位 $idx 对比度不足: $diff", diff > 0.45f)
        }
        darkPalette.forEachIndexed { idx, tone ->
            assertEquals(idx, tone.slotIndex)
            val diff = abs(tone.onContainer.luminance() - tone.container.luminance())
            assertTrue("深色模式槽位 $idx 对比度不足: $diff", diff > 0.45f)
        }
    }
}
