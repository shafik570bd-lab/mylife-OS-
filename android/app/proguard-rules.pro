# ProGuard / R8 rules for MyLife OS native Android app

# Keep Room database, entities, and DAOs
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep @androidx.room.Dao interface * { *; }
-keep class com.mylifeos.app.data.local.** { *; }
-dontwarn androidx.room.paging.**

# Keep DataStore preferences classes
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}

# Keep WorkManager Workers constructed reflectively
-keep class com.mylifeos.app.planner.** extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Keep Backup archive contracts & validated models
-keep class com.mylifeos.app.security.BackupArchiveContract { *; }
-keep class com.mylifeos.app.data.backup.** { *; }

# Keep AndroidX BiometricPrompt callbacks and framework integration
-keep class androidx.biometric.** { *; }

# Keep source file names and line numbers for readable local crash traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Remove verbose debug/info logs in release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
