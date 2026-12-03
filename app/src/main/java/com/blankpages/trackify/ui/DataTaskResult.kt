package com.blankpages.trackify.ui

import android.content.Context
import com.blankpages.trackify.R

/** Outcome of a data operation. The UI owns the localized text. */
sealed interface DataTaskResult {
    data object CsvExported : DataTaskResult
    data object CsvExportFailed : DataTaskResult
    data object BackupExported : DataTaskResult
    data object BackupExportFailed : DataTaskResult
    data object BackupUnreadable : DataTaskResult
    data class BackupRestored(val logCount: Int) : DataTaskResult
    data class BackupRestoreFailed(val detail: String?) : DataTaskResult
    data object DataReset : DataTaskResult
    data class DataResetFailed(val detail: String?) : DataTaskResult
}

/** Resolves a [DataTaskResult] into a localized toast message. */
fun DataTaskResult.message(context: Context): String = when (this) {
    DataTaskResult.CsvExported -> context.getString(R.string.data_csv_exported)
    DataTaskResult.CsvExportFailed -> context.getString(R.string.data_csv_export_failed)
    DataTaskResult.BackupExported -> context.getString(R.string.data_backup_saved)
    DataTaskResult.BackupExportFailed -> context.getString(R.string.data_backup_save_failed)
    DataTaskResult.BackupUnreadable -> context.getString(R.string.data_backup_unreadable)
    is DataTaskResult.BackupRestored -> context.getString(R.string.data_restore_done, logCount)
    is DataTaskResult.BackupRestoreFailed -> context.getString(R.string.data_restore_failed, detail.orEmpty())
    DataTaskResult.DataReset -> context.getString(R.string.data_reset_done)
    is DataTaskResult.DataResetFailed -> context.getString(R.string.data_reset_failed, detail.orEmpty())
}
