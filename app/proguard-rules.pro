# Keep Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.companionai.app.**$$serializer { *; }
-keepclassmembers class com.companionai.app.** { *** Companion; }
-keepclasseswithmembers class com.companionai.app.** { kotlinx.serialization.KSerializer serializer(...); }

# Keep WebView JavascriptInterface
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Keep Room entities & DAOs
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Keep Ktor / OkHttp / SLF4J
-dontwarn io.ktor.**
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.slf4j.**
-keep class io.ktor.** { *; }

# Keep Koin
-keep class org.koin.** { *; }

# Keep Media3
-dontwarn androidx.media3.**

# Keep Rive native runtime
-keep class app.rive.** { *; }
-dontwarn app.rive.**
