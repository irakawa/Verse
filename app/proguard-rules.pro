


-keep class org.jaudiotagger.** { *; }
-dontwarn org.jaudiotagger.**

-dontwarn java.awt.**
-dontwarn javax.imageio.**
-dontwarn javax.swing.**

# --- ROOM ---
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep class * extends androidx.room.migration.Migration { *; }


-keep @dagger.hilt.android.HiltAndroidApp class * { *; }
-keep @dagger.hilt.android.AndroidEntryPoint class * { *; }
-keepclassmembers class * {
    @javax.inject.Inject <init>(...);
    @javax.inject.Inject <fields>;
}


-keep class androidx.media3.** { *; }
-keep interface androidx.media3.** { *; }
-dontwarn androidx.media3.**

# --- DATASTORE ---
-keep class androidx.datastore.** { *; }


-keep class coil3.** { *; }
-dontwarn coil3.**


-keep class androidx.palette.** { *; }
-keep class androidx.window.** { *; }


-keep class android.media.audiofx.** { *; }


-keep class com.verse.music.domain.model.** { *; }
-keep class com.verse.music.data.db.** { *; }


-keepattributes Signature
-keepattributes *Annotation*
-keepattributes InnerClasses,EnclosingMethod
-keepattributes SourceFile,LineNumberTable
-keepclassmembers enum * { *; }


-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

-keep class * implements androidx.glance.appwidget.action.ActionCallback { <init>(); }
