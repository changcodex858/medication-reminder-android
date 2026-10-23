package com.example.medicationreminder.domain

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class SymptomGuideTest {
    private fun guide() = SymptomGuide.parse(File("src/main/assets/symptom_reference.md").readText())

    @Test fun `all source entries combinations levels and cautions are retained`() {
        val data = guide()
        assertEquals((1..56).toList(), data.entries.map { it.number })
        assertEquals(11, data.combinations.size)
        assertEquals(4, data.levels.size)
        assertEquals(5, data.notes.size)
        assertEquals(2, data.introduction.size)
        assertTrue(data.entries.first { it.number == 22 }.advice.contains("即使自行消失也不能忽视"))
        assertTrue(data.entries.first { it.number == 51 }.advice.contains("https://www.nei.nih.gov/"))
    }

    @Test fun `search includes symptom causes advice and multiple keywords`() {
        val entries = guide().entries
        assertEquals(listOf(51), entries.filter { it.matches("闭角型") }.map { it.number })
        assertTrue(entries.first { it.number == 2 }.matches("口渴 血糖"))
        assertEquals(56, entries.count { it.matches("  ") })
        assertTrue(entries.none { it.matches("不存在的关键词xyz") })
    }

    @Test(expected = IllegalArgumentException::class)
    fun `truncated content is not silently presented as complete`() {
        SymptomGuide.parse("| **1** | 症状 | 原因 | 建议 |")
    }
}
