# kotlinx.serialization: keep generated serializers for settings/content/weather models.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class com.salahview.core.** {
    *** Companion;
}
-keepclasseswithmembers class com.salahview.core.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.salahview.core.**$$serializer { *; }
