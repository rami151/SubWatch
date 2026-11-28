# SubWatch R8 / ProGuard rules

# Room Database and Entities
-keep class androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**
-keep class com.example.subwatch.data.entity.** { *; }
-keep class com.example.subwatch.data.model.** { *; }
-keep class com.example.subwatch.data.database.** { *; }
-keep class com.example.subwatch.data.dao.** { *; }

# WorkManager
-keep class androidx.work.Worker
-keep class androidx.work.ListenableWorker
-keep class com.example.subwatch.worker.ReminderWorker { *; }

# UI & Navigation components (reflection-based instantiation)
-keep class androidx.navigation.** { *; }
-keep class com.example.subwatch.ui.** { *; }
-keep class com.example.subwatch.MainActivity { *; }

# Keep Material & AndroidX View classes referenced in XML
-keep class com.google.android.material.** { *; }
-keepclassmembers class * extends androidx.fragment.app.Fragment {
    public <init>();
}
