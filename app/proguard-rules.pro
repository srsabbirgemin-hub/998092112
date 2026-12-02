# Project-specific ProGuard / R8 keep rules for SRS AI APK

-keepattributes SourceFile,LineNumberTable
-keepattributes Signature,InnerClasses,EnclosingMethod

# Keep Moshi models & generated adapters
-keepclassmembers class com.example.data.model.** { *; }
-keepclassmembers class com.example.data.ai.** { *; }
-keepclassmembers class com.example.agent.** { *; }
-keepclassmembers class com.example.skills.** { *; }

# Moshi reflection fallback
-keep class com.squareup.moshi.** { *; }
-dontwarn com.squareup.moshi.**

# Retrofit & OkHttp
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**

# Room entities
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
