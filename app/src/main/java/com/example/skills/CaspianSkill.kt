package com.example.skills

import com.squareup.moshi.Moshi
import kotlin.math.roundToLong

data class CaspianDataReport(
    val format: String,
    val rowCount: Int,
    val columns: List<String>,
    val numericSummaries: List<String>
) {
    fun toPromptContext(): String = buildString {
        appendLine("[Caspian Structured Data Analytics]")
        appendLine("Format: $format | Rows: $rowCount")
        if (columns.isNotEmpty()) {
            appendLine("Schema Columns: ${columns.joinToString(", ")}")
        }
        if (numericSummaries.isNotEmpty()) {
            appendLine("Deterministic Column Metrics:")
            numericSummaries.forEach { appendLine("- $it") }
        }
    }
}

/**
 * Inspired by TryCaspian/caspian-sdk:
 * Provides deterministic structured CSV/JSON schema parsing, numeric column aggregation
 * (sum, avg, min, max), and commerce/KPI calculation verification for AI workflows.
 */
object CaspianSkill {

    private val moshi: Moshi by lazy { Moshi.Builder().build() }

    fun analyzeRawData(raw: String): CaspianDataReport? {
        val trimmed = raw.trim()
        if (trimmed.length < 4) return null

        if (trimmed.startsWith("[") || trimmed.startsWith("{")) {
            analyzeJson(trimmed)?.let { return it }
        }
        return analyzeCsv(trimmed)
    }

    private fun analyzeJson(trimmed: String): CaspianDataReport? {
        return try {
            val parsed = moshi.adapter(Any::class.java).fromJson(trimmed) ?: return null
            val rows: List<Map<*, *>> = when (parsed) {
                is List<*> -> parsed.filterIsInstance<Map<*, *>>()
                is Map<*, *> -> {
                    val firstList = parsed.values.firstOrNull { it is List<*> } as? List<*>
                    firstList?.filterIsInstance<Map<*, *>>()?.takeIf { it.isNotEmpty() }
                        ?: listOf(parsed)
                }
                else -> return null
            }
            if (rows.isEmpty()) return null

            val columns = linkedSetOf<String>()
            val numericCols = mutableMapOf<String, MutableList<Double>>()
            for (row in rows.take(500)) {
                for ((rawKey, value) in row) {
                    val key = rawKey?.toString() ?: continue
                    columns.add(key)
                    val num = when (value) {
                        is Number -> value.toDouble()
                        is String -> value.replace(",", "").trim().toDoubleOrNull()
                        else -> null
                    }
                    if (num != null && num.isFinite()) {
                        numericCols.getOrPut(key) { mutableListOf() }.add(num)
                    }
                }
            }
            if (columns.isEmpty()) return null

            val summaries = numericCols.entries.take(10).map { (col, vals) ->
                formatColumnSummary(col, vals)
            }
            CaspianDataReport(
                format = "JSON",
                rowCount = rows.size,
                columns = columns.take(20),
                numericSummaries = summaries
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun analyzeCsv(trimmed: String): CaspianDataReport? {
        val lines = trimmed.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.size < 2) return null
        val delimiter = when {
            lines.first().contains(',') -> ','
            lines.first().contains('\t') -> '\t'
            else -> return null
        }

        val headers = splitCsvLine(lines.first(), delimiter)
        if (headers.size < 2 || headers.size > 40) return null

        val numericCols = mutableMapOf<Int, MutableList<Double>>()
        var validRows = 0
        for (line in lines.drop(1).take(500)) {
            val cells = splitCsvLine(line, delimiter)
            if (cells.size != headers.size) continue
            validRows++
            cells.forEachIndexed { idx, cell ->
                val cleaned = cell.replace(",", "").replace("$", "").replace("%", "").trim()
                val num = cleaned.toDoubleOrNull()
                if (num != null && num.isFinite()) {
                    numericCols.getOrPut(idx) { mutableListOf() }.add(num)
                }
            }
        }
        if (validRows == 0) return null

        val summaries = numericCols.entries.take(10).map { (idx, vals) ->
            formatColumnSummary(headers[idx], vals)
        }
        return CaspianDataReport(
            format = "CSV",
            rowCount = validRows,
            columns = headers,
            numericSummaries = summaries
        )
    }

    private fun splitCsvLine(line: String, delimiter: Char): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == delimiter && !inQuotes -> {
                    result.add(current.toString().trim())
                    current.clear()
                }
                else -> current.append(ch)
            }
        }
        result.add(current.toString().trim())
        return result
    }

    private fun formatColumnSummary(column: String, values: List<Double>): String {
        val sum = values.sum()
        val avg = sum / values.size
        val min = values.min()
        val max = values.max()
        return "$column (n=${values.size}): sum=${fmt(sum)}, avg=${fmt(avg)}, min=${fmt(min)}, max=${fmt(max)}"
    }

    private fun fmt(value: Double): String {
        val rounded = (value * 100.0).roundToLong() / 100.0
        return if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString()
    }
}
