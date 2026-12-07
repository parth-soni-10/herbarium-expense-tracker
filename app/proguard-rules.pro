# Room keeps generated implementations; entities are accessed directly by generated code.
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep @androidx.room.Entity class * { *; }
-dontwarn org.jetbrains.annotations.**

# Keep enum values used via DataStore serialisation.
-keepclassmembers enum com.herbarium.app.data.prefs.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Compose runtime is fine; this avoids stripping the tooling annotation.
-dontwarn androidx.compose.**

# Strip debug logging from release.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
}
