# Open-source app: shrink but don't obfuscate (readable stack traces, lower reflection risk)
-dontobfuscate
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod
-keepclassmembers class com.myhealth.app.data.** { *; }
# kotlinx.serialization
-keepclassmembers @kotlinx.serialization.Serializable class com.myhealth.app.** {
    *** Companion;
    *** INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.myhealth.app.**$$serializer { *; }
-keepclasseswithmembers class com.myhealth.app.** { kotlinx.serialization.KSerializer serializer(...); }
# Room entities/DAOs
-keep class com.myhealth.app.data.local.** { *; }
# WorkManager workers
-keep class com.myhealth.app.data.worker.** { *; }
# AppWidget provider
-keep class com.myhealth.app.widget.** { *; }
