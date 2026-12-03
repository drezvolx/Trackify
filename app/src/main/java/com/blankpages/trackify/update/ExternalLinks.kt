package com.blankpages.trackify.update

import android.content.Context
import android.content.Intent
import android.net.Uri

/** Opens an external link in the browser. Does not modify app data. */
fun openExternalUrl(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}
