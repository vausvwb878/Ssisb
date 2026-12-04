# filepath: app/proguard-rules.pro
-keep class com.onemusic.app.model.** { *; }
-keep class com.onemusic.app.rust.RustBridge { *; }
-keepnames class kotlinx.coroutines.** { *; }
-dontwarn androidx.media3.**
