# AI Comic Creator Proguard Rules

# Hilt rules
-keep class * { @dagger.hilt.android.EntryPoint *; }
-keep class * { @dagger.hilt.EntryPoints *; }
-keep class * { @dagger.hilt.InstallIn *; }
-keep class * { @dagger.hilt.android.lifecycle.HiltViewModel *; }
-keep class * { @dagger.hilt.android.scopes.ActivityRetainedScoped *; }

# Room rules
-keep class * extends androidx.room.RoomDatabase {
    <init>(...);
}
-keep class * implements androidx.room.RoomDatabase {
    <init>(...);
}
-keep @androidx.room.Entity class * { *; }
-keep class * extends androidx.room.RoomOpenHelper

# Retrofit & OkHttp rules
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keepattributes AnnotationDefault

# Keep Retrofit types
-keep class retrofit2.** { *; }
-keepattributes Signature
-keepattributes Exceptions

# OkHttp rules
-keep class okhttp3.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**

# Gson rules
-keepattributes Signature
-keepattributes *Annotation*
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-keep class com.google.gson.** { *; }

# Serialization rules
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keepclassmembers class * {
    @kotlinx.serialization.Serializable *;
}

# Keep our domain and entity models from being obfuscated, as they are serialized/database tables
-keep class com.example.domain.model.** { *; }
-keep class com.example.data.local.** { *; }
-keep class com.example.data.remote.** { *; }
