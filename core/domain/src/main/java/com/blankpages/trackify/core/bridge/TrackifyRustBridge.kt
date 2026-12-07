package com.blankpages.trackify.core.bridge

import org.json.JSONObject

object TrackifyRustBridge {
    @Volatile
    private var loaded = false
    private val lock = Any()

    fun isAvailable(): Boolean = ensureLoaded()

    private fun ensureLoaded(): Boolean {
        if (loaded) return true
        synchronized(lock) {
            if (loaded) return true
            loaded = runCatching { System.loadLibrary("trackify_core") }.isSuccess
            return loaded
        }
    }

    @JvmStatic
    external fun nativeEval(request: String): String

    fun eval(fn: String, args: JSONObject = JSONObject()): JSONObject {
        if (!ensureLoaded()) return JSONObject().put("ok", false).put("error", "rust library not loaded")
        val req = JSONObject().put("fn", fn).put("args", args).toString()
        val raw = runCatching { nativeEval(req) }.getOrElse { e ->
            return JSONObject().put("ok", false).put("error", (e.message ?: "native eval failed"))
        }
        return runCatching { JSONObject(raw) }.getOrElse {
            JSONObject().put("ok", false).put("error", "bad native response")
        }
    }

    fun evalValue(fn: String, args: JSONObject = JSONObject()): Any? {
        val res = eval(fn, args)
        if (!res.optBoolean("ok", false)) return null
        return res.opt("value")
    }
}
