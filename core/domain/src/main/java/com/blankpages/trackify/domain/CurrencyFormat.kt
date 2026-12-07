package com.blankpages.trackify.domain

import com.blankpages.trackify.core.bridge.TrackifyRustBridge
import java.text.NumberFormat
import java.util.Locale
import org.json.JSONObject

private val idLocale = Locale.forLanguageTag("id-ID")
private val idrFormatPool = ThreadLocal.withInitial {
    NumberFormat.getCurrencyInstance(idLocale).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }
}

fun Double.toRupiah(): String {
    val rust = TrackifyRustBridge.evalValue("to_rupiah", JSONObject().put("amount", this))
    if (rust is String && rust.isNotBlank()) return rust
    return idrFormatPool.get()?.format(this) ?: "Rp ${toLong()}"
}
