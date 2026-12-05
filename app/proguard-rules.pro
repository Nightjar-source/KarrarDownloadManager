# Release keep rules for R8 (full mode). Verified by CI task
# :app:minifyReleaseWithR8 — no local Gradle build in this environment.
#
# Kotlin serialization generated serializers are looked up reflectively.
-keep,includedescriptorclasses class com.karrar.downloadmanager.**$$serializer { *; }
-keepclassmembers class com.karrar.downloadmanager.** { *** Companion; }
-keepclasseswithmembers class com.karrar.downloadmanager.** {
    kotlinx.serialization.KSerializer serializer(...);
}
# Room-generated implementations are created by reflection.
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class com.karrar.downloadmanager.core.database.** { *; }
# Domain/model types cross serialization and UI boundaries.
-keep class com.karrar.downloadmanager.core.model.** { *; }
# youtubedl-android boots a bundled Python runtime through JNI and parses its
# JSON with Jackson reflectively. Keep the wrapper + Jackson models.
-keep class com.yausername.** { *; }
-keep class com.fasterxml.jackson.** { *; }
-dontwarn com.yausername.**
-dontwarn com.fasterxml.jackson.**
# Apache Commons Compress is invoked by youtubedl-common's ZipUtils.unzip and
# uses reflection/service-loading internally. Without keeps, R8 renames a class
# it needs at runtime: release builds then crash unzipping the bundled Python
# runtime with `java.lang.NoClassDefFoundError` / `class X is not a concrete
# class`. Keep the whole library. Commons IO is used for copying.
-keep class org.apache.commons.compress.** { *; }
-keepnames class org.apache.commons.compress.** { *; }
-keep class org.apache.commons.io.** { *; }

-dontwarn org.apache.commons.**

-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
# Media3 / OkHttp use reflection/service loading on some OEM paths.
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.slf4j.impl.**
