# JNI > Keep Rust bridge used by native RegisterNatives/name binding.
-keep class com.blankpages.trackify.core.bridge.TrackifyRustBridge {
    native <methods>;
    *;
}
