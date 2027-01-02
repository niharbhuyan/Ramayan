# Project-specific R8/ProGuard rules for Ramayan release builds.

# Preserve readable line numbers in deobfuscated Play Console crash/ANR reports
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve generic signatures, annotations, and Kotlin metadata for Room / Firebase / Retrofit / Moshi
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*

# Room database generated implementations and entities
-keep class * extends androidx.room.RoomDatabase
-keep class com.example.data.db.** { *; }

# Keep Data class models referenced in Room queries
-keep @androidx.room.Entity class * { *; }

# OkHttp / Okio optional platform warnings
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Coil / Compose / Coroutines safety
-dontwarn kotlinx.coroutines.**

# Google Mobile Ads / Play Services
-keep public class com.google.android.gms.ads.** { public *; }
-keep public class com.google.ads.** { public *; }

# Jetpack Media3 / ExoPlayer optional extensions
-dontwarn androidx.media3.**

