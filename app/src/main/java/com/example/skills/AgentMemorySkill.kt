package com.example.skills

import com.example.data.model.AgentMemory

/**
 * Relevance-ranked memory retrieval inspired by rohitg00/agentmemory.
 */
object AgentMemorySkill {

    private val recallPrefixRegex = Regex(
        pattern = """^(?:recall|memories|memory|মনে কর|মনে করো কি|আমার মেমোরি)\s*[:\-–]?\s*(.*)$""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    fun isRecallQuery(prompt: String): Boolean = recallPrefixRegex.matches(prompt.trim())

    fun rankRelevantMemories(
        prompt: String,
        memories: List<AgentMemory>,
        limit: Int = 18
    ): List<AgentMemory> {
        val active = memories.filter { it.enabled }
        if (active.isEmpty()) return emptyList()

        val tokens = prompt.lowercase()
            .split(Regex("""[^\p{L}\p{N}]+"""))
            .filter { it.length >= 2 }
            .toSet()

        if (tokens.isEmpty()) {
            return active.sortedByDescending { it.updatedAt }.take(limit)
        }

        return active.sortedByDescending { mem ->
            val haystack = "${mem.title} ${mem.content} ${mem.category}".lowercase()
            var score = 0
            for (token in tokens) {
                if (haystack.contains(token)) score += 10
            }
            if (mem.category.equals("PREFERENCE", ignoreCase = true)) score += 2
            score * 1_000_000L + (mem.updatedAt / 1000L)
        }.take(limit)
    }
}
