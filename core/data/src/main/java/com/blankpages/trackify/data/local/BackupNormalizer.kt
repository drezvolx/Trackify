package com.blankpages.trackify.data.local

import com.blankpages.trackify.domain.BackupPayload
import com.blankpages.trackify.domain.CourierNote
import com.blankpages.trackify.domain.DailyLog
import com.blankpages.trackify.domain.NotePhoto
import com.blankpages.trackify.domain.SavedLocation

/**
 * Prepares the backup payload before writing to Room. JSON format is intentionally
 * not changed: normalization happens right before restore, so old backups remain
 * readable and the schema 8 contract is unchanged.
 */
object BackupNormalizer {
    const val MAX_PHOTOS_PER_NOTE = 5

    data class Result(
        val logs: List<DailyLog>,
        val locations: List<SavedLocation>,
        val notes: List<CourierNote>,
        val photos: List<NotePhoto>,
        val droppedPhotos: Int,
    )

    fun normalize(payload: BackupPayload): Result {
        val logs = payload.logs.associateBy { it.date }.values.toList()
        val locations = payload.locations.associateBy { it.id }.values.toList()
        val notes = payload.notes.associateBy { it.id }.values.toList()
        // id = 0 will be replaced by Room on insert, so photos must not reference it.
        val validNoteIds = notes.mapTo(HashSet(notes.size)) { it.id }.filterTo(HashSet()) { it > 0 }

        val perNote = HashMap<Int, Int>(notes.size)
        val photos = ArrayList<NotePhoto>(payload.notePhotos.size)
        var droppedPhotos = 0

        for (photo in payload.notePhotos) {
            val used = perNote[photo.noteId] ?: 0
            val invalidReference = photo.noteId !in validNoteIds
            val invalidPath = photo.path.isBlank()
            val overQuota = used >= MAX_PHOTOS_PER_NOTE
            if (invalidReference || invalidPath || overQuota) {
                droppedPhotos++
                continue
            }
            perNote[photo.noteId] = used + 1
            // id = 0 lets Room assign a new primary key; ordering is computed
            // from a local counter, not repeated count() like in the old engine.
            photos += photo.copy(id = 0, sortOrder = used)
        }

        return Result(logs, locations, notes, photos, droppedPhotos)
    }
}
