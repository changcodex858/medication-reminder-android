package com.example.medicationreminder.domain

data class SymptomEntry(val number: Int, val title: String, val causes: String, val advice: String) {
    fun matches(query: String): Boolean = query.trim().split(Regex("\\s+"))
        .all { term -> listOf(number.toString(), title, causes, advice).any { it.contains(term, ignoreCase = true) } }
}

data class SymptomGuide(
    val entries: List<SymptomEntry>,
    val levels: List<List<String>>,
    val combinations: List<List<String>>,
    val introduction: List<String>,
    val notes: List<String>,
) {
    companion object {
        fun parse(markdown: String): SymptomGuide {
            val entries = mutableListOf<SymptomEntry>()
            val levels = mutableListOf<List<String>>()
            val combinations = mutableListOf<List<String>>()
            val lines = markdown.lines()
            for (line in lines.filter { it.trim().startsWith("|") }) {
                val cells = line.trim().removePrefix("|").removeSuffix("|").split('|').map(String::trim)
                val number = cells.first().replace("**", "").toIntOrNull()
                when {
                    cells.size == 4 && number != null -> entries += SymptomEntry(number, cells[1], cells[2], cells[3])
                    cells.size == 2 && cells[0].startsWith("**") -> levels += cells
                    cells.size == 3 && cells[0] != "症状组合" && !cells[0].startsWith("---") -> combinations += cells
                }
            }
            require(entries.map { it.number } == (1..56).toList()) { "症状资料不完整" }
            require(levels.size == 4 && combinations.size == 11) { "就医说明不完整" }
            return SymptomGuide(entries, levels, combinations,
                lines.filter { it.startsWith("**症状是线索") || it.startsWith("**急症警报") },
                lines.filter { it.startsWith("- ") }.map { it.removePrefix("- ") })
        }
    }
}
