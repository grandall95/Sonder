# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.

# Keep annotations, generic signatures, and reflection metadata required by Room, WorkManager, and Compose
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,Exceptions,SourceFile,LineNumberTable

# Rename source file attribute safely for stack traces in release builds
-renamesourcefileattribute SourceFile

# Room Database & Entities
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class androidx.room.Room { *; }
-keep class androidx.sqlite.db.** { *; }

# WorkManager & Sonder CoroutineWorkers (AutoBackupWorker, AutoReportExportWorker)
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.work.Worker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.work.CoroutineWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# BroadcastReceivers invoked by Android system / AlarmManager
-keep class com.example.data.reminder.ReminderReceiver { *; }
-keep class com.example.data.reminder.BootReceiver { *; }

# Home Screen Widgets, Config Activity, and Quick Settings TileServices
-keep class com.example.widgets.** { *; }
-keep class com.example.tiles.** { *; }

# DataStore Preferences
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}

# Google Play In-App Updates
-keep class com.google.android.play.core.appupdate.** { *; }
-keep class com.google.android.play.core.install.** { *; }
-dontwarn com.google.android.play.core.**
-dontwarn com.google.errorprone.annotations.**

# PDFBox-Android & FontBox (used for PDF report generation and AES-256 PDF encryption)
-keep class com.tom_roush.pdfbox.** { *; }
-keep class com.tom_roush.fontbox.** { *; }
-keep class com.tom_roush.harmony.** { *; }
-dontwarn com.tom_roush.pdfbox.**
-dontwarn com.tom_roush.fontbox.**
-dontwarn org.apache.commons.logging.**
-dontwarn javax.xml.**
-dontwarn java.awt.**

# BouncyCastle (used by PDFBox AES-256 encryption and security helpers)
-keep class org.bouncycastle.** { *; }
-dontwarn org.bouncycastle.**

# OkHttp & Okio
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.**

# ML Kit GenAI Prompt (Gemini Nano on-device integration)
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.**

# AndroidX Biometric
-keep class androidx.biometric.** { *; }

# Preserve model classes & enum values referenced via name()/valueOf() or Room/JSON mapping
-keepclassmembers enum com.example.data.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keep class com.example.data.model.** { *; }
