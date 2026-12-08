# Keep serialized enum names intact for JSON storage and NFC brand/category mapping
-keepclassmembers enum com.iccardwallet.app.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    <fields>;
}

-keep enum com.iccardwallet.app.model.IcCardBrand
-keep enum com.iccardwallet.app.model.TransactionCategory

# Fix Room 2.6.1 / WorkManager R8 full-mode bug: keep RoomDatabase no-arg constructors
-keep class * extends androidx.room.RoomDatabase {
    <init>();
}
-keep class androidx.work.impl.WorkDatabase_Impl {
    <init>();
}
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Keep WorkManager worker and AppWidget receiver/config classes intact under R8
-keep class com.iccardwallet.app.notifications.RescanReminderWorker { *; }
-keep class com.iccardwallet.app.widget.** { *; }

# Preserve line numbers and source file names for readable crash stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
