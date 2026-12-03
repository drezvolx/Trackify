package com.blankpages.trackify.performance

/** A single Room query measurement. `sql` already has bound placeholders. */
data class QuerySignal(val sql: String, val durationMs: Long)

/** Classification result. [signature] is used to suppress duplicate logs. */
data class QueryVerdict(val slow: Boolean, val signature: String, val suggestion: String?)

/**
 * Pure rules for turning slow queries into actionable suggestions.
 * No IO, no logging, no Room dependency.
 */
object QueryGuardPolicy {

    /** Duration-based evaluation, used when the caller actually measures time. */
    fun evaluate(signal: QuerySignal, budget: AdaptiveBudget): QueryVerdict {
        if (signal.durationMs < budget.queryWarnMs) {
            return QueryVerdict(slow = false, signature = signatureOf(signal.sql), suggestion = null)
        }
        return QueryVerdict(
            slow = true,
            signature = signatureOf(signal.sql),
            suggestion = shapeSuggestion(signal.sql)
                ?: "Query melewati ambang anggaran; periksa rencana query dan seleksi kolom.",
        )
    }

    /**
     * Evaluation without timing. Used by RoomQueryGuard because `QueryCallback` does not
     * provide start/end time. What is reported is potential problems,
     * not a claim that the query is actually slow.
     */
    fun evaluateShape(sql: String): QueryVerdict {
        val suggestion = shapeSuggestion(sql)
        return QueryVerdict(slow = suggestion != null, signature = signatureOf(sql), suggestion = suggestion)
    }

    fun signatureOf(sql: String): String = WHITESPACE.replace(sql, " ").trim().take(MAX_SIGNATURE)

    private fun shapeSuggestion(sql: String): String? {
        val upper = sql.uppercase()
        return when {
            "LIKE" in upper && "ORDER BY" in upper ->
                "Prefix LIKE + ORDER BY: gunakan rentang date >= start AND date < end " +
                    "supaya index primary key terpakai."

            "LIKE" in upper ->
                "Prefix LIKE: pertimbangkan rentang setara daripada LIKE '...%'."

            "ORDER BY" in upper && "courier_notes" in upper ->
                "courier_notes ORDER BY tanpa index komposit: evaluasi index " +
                    "(isResolved, isPinned, id) pada rilis berikutnya."

            "ORDER BY" in upper && "note_photos" in upper ->
                "note_photos ORDER BY: evaluasi index komposit (noteId, sortOrder, id)."

            "UPDATE" in upper && "linkedLocationId" in sql ->
                "UPDATE linkedLocationId tanpa index: evaluasi index pada kolom tersebut."

            else -> null
        }
    }

    private val WHITESPACE = Regex("\\s+")
    private const val MAX_SIGNATURE = 160
}
