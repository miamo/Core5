# Keep anonymized source filenames and line numbers for Play Console crash stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Gson & Backup JSON serialization models
-keepattributes Signature, *Annotation*
-keep class com.miamo.core5.model.** { *; }
-keep class com.miamo.core5.service.BackupService$BackupData { *; }
-keep interface com.miamo.core5.widget.** { *; }

# LiteRT / TFLite runtime (consumer rules are bundled, keep JNI entry points safe)
-keep class org.tensorflow.lite.** { *; }

# Room paging optional integration warning suppression
-dontwarn androidx.room.paging.**

# Strip verbose and debug logs from production Release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
