# Keep serialization & Rhino classes intact
-keepattributes *Annotation*
-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
}
-dontwarn org.mozilla.javascript.**
