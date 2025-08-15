# Magic Radio App - ProGuard Rules for Release Build

# Keep line numbers for crash reporting
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep application class
-keep public class com.blackfruitapps.cfwn.magicradio2.** { *; }

# Keep MainActivity and its methods (used in layout onClick)
-keep public class com.blackfruitapps.cfwn.magicradio2.MainActivity {
    public void onPlayToggleClicked(android.view.View);
    public <init>(...);
}

# Keep BroadcastReceiver
-keep public class com.blackfruitapps.cfwn.magicradio2.MainActivity$AudioPlayerBroadcastReceiver { *; }

# Keep Constants
-keep public class com.blackfruitapps.cfwn.magicradio2.Constants { *; }

# ExoPlayer rules
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# AndroidX rules
-keep class androidx.** { *; }
-dontwarn androidx.**

# OkHttp rules
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }

# Remove logging in release
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
}

# Keep serialization
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}

# Keep enum values
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Optimization settings
-optimizations !code/simplification/arithmetic,!field/*,!class/merging/*
-optimizationpasses 5
-allowaccessmodification
