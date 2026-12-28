# Project-specific R8 / ProGuard keep rules for ICasts

# Retrofit service interfaces and generic signatures
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keepattributes AnnotationDefault
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-keep class com.example.data.remote.** { *; }

# Moshi KSP-generated adapters (keep constructors used reflectively by Moshi.Builder)
-keep class com.squareup.moshi.** { *; }
-keep @com.squareup.moshi.JsonClass class * { *; }
-keepclassmembers class * extends com.squareup.moshi.JsonAdapter {
    public <init>(com.squareup.moshi.Moshi);
    public <init>(com.squareup.moshi.Moshi, java.lang.reflect.Type[]);
}
-keep class *JsonAdapter {
    public <init>(com.squareup.moshi.Moshi);
}

# Room database & entities
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keepclassmembers class * {
    @androidx.room.Dao *;
}

# OkHttp optional platform warnings
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Media3 / ExoPlayer & session metadata
-keep class androidx.media3.session.** { *; }
-dontwarn androidx.media3.**

# Kyant0 Liquid Glass backdrop reflection/RenderEffect safety
-keep class com.kyant.backdrop.** { *; }
-keep class com.kyant.shapes.** { *; }

# Keep Android AppWidget providers & WorkManager workers
-keep class com.example.widget.** { *; }
-keep class * extends androidx.work.CoroutineWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
