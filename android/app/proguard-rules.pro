# Kotlinx Serialization keep rules
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.echoesofchoice.app.domain.**$$serializer { *; }
-keepclassmembers class com.echoesofchoice.app.domain.** {
    *** Companion;
}
-keepclasseswithmembers class com.echoesofchoice.app.domain.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.echoesofchoice.app.data.**$$serializer { *; }
-keepclassmembers class com.echoesofchoice.app.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.echoesofchoice.app.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# OkHttp / JSR-305
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement

# WorkManager workers
-keep class com.echoesofchoice.app.notifications.** extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Room / WorkManager database reflection constructors (R8 full mode strips <init>() without this)
-keep class * extends androidx.room.RoomDatabase {
    public <init>();
}
-keep class androidx.work.impl.WorkDatabase_Impl {
    public <init>();
    *;
}

