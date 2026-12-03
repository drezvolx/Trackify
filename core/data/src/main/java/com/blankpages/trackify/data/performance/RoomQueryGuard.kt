package com.blankpages.trackify.data.performance

import android.util.Log
import androidx.room.RoomDatabase
import com.blankpages.trackify.performance.TrackifyGovernor

/**
 * Connects `RoomDatabase.QueryCallback` to TPG. Room 2.7.1 only
 * provides `onQuery(sqlQuery, bindArgs)` without start/end time, so
 * this guard reports **risky query shape**, not duration. Callbacks
 * run on the query thread; work is limited to one classification and
 * one log already de-duplicated by the governor.
 */
class RoomQueryGuard(
    private val governor: TrackifyGovernor,
    private val onVerdict: (String) -> Unit = { Log.i(TAG, it) },
) : RoomDatabase.QueryCallback {

    override fun onQuery(sqlQuery: String, bindArgs: List<Any?>) {
        val verdict = governor.recordQueryShape(sqlQuery) ?: return
        val suggestion = verdict.suggestion ?: return
        onVerdict("$POTENTIAL_PREFIX ${verdict.signature} -> $suggestion")
    }

    private companion object {
        const val TAG = "TPG/Room"
        const val POTENTIAL_PREFIX = "Query berpotensi lambat"
    }
}
