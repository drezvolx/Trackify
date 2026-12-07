package com.blankpages.trackify.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.blankpages.trackify.R

/** Opens an external link in the browser. Does not modify app data. */
fun openExternalUrl(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    val ok = runCatching { context.startActivity(intent) }.isSuccess
    if (!ok) {
        Toast.makeText(context, context.getString(R.string.update_open_failed), Toast.LENGTH_SHORT).show()
    }
}
