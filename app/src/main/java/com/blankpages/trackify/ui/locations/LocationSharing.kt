package com.blankpages.trackify.ui.locations

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.blankpages.trackify.R
import com.blankpages.trackify.domain.LocationShareLabels
import com.blankpages.trackify.domain.LocationShareText
import com.blankpages.trackify.domain.SavedLocation
import java.io.File

/** Single entry point for sharing a location: app-storage photo plus formatted text. */
internal object LocationSharing {
    fun share(context: Context, location: SavedLocation) {
        val text = LocationShareText.build(
            customerName = location.customerName.ifBlank {
                context.getString(R.string.location_customer_number, location.id.coerceAtLeast(1))
            },
            landmarkNote = location.landmarkNote,
            latitude = location.latitude,
            longitude = location.longitude,
            labels = LocationShareLabels(
                recipient = context.getString(R.string.location_share_recipient),
                detail = context.getString(R.string.location_share_detail),
                maps = context.getString(R.string.location_share_maps),
                footer = context.getString(R.string.location_share_footer),
            ),
        )
        val photo = location.photoPath.takeIf { it.isNotBlank() }?.let(::File)?.takeIf(File::exists)
        val intent = if (photo != null) {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", photo)
            Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, text)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
        }
        context.startActivity(
            Intent.createChooser(intent, context.getString(R.string.location_share_chooser)),
        )
    }
}
