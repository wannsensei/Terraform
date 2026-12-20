# TERRAFOLD Release R8 / ProGuard Keep Rules

-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve Kotlin Serialization runtime & annotated save/domain models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.example.domain.model.**$$serializer { *; }
-keepclassmembers class com.example.domain.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.domain.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Preserve Room entities & generated database classes
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep class com.example.persistence.** { *; }

# Preserve libGDX & Box2D JNI classes/callbacks
-verbose
-dontwarn android.support.**
-dontwarn com.badlogic.gdx.controllers.android.AndroidControllers
-dontwarn com.badlogic.gdx.jnigen.**
-keepclassmembers class com.badlogic.gdx.backends.android.AndroidInput* {
    <init>(com.badlogic.gdx.Application, android.content.Context, java.lang.Object, com.badlogic.gdx.backends.android.AndroidApplicationConfiguration);
}
-keepclassmembers class com.badlogic.gdx.physics.box2d.World {
    boolean contactFilter(long, long);
    void beginContact(long);
    void endContact(long);
    void preSolve(long, long);
    void postSolve(long, long);
    boolean reportFixture(long);
    float reportRayFixture(long, float, float, float, float, float);
}
-keep class com.badlogic.gdx.physics.box2d.** { *; }
-keep class com.badlogic.gdx.utils.SharedLibraryLoader { *; }
-keep class com.badlogic.gdx.backends.android.** { *; }
