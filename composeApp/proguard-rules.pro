# R8 rules for the Android release build. Most libraries (kotlinx.serialization, Room, Koin, Ktor, Coil) ship their
# own consumer rules, so only project-specific additions belong here.

# Keep file names and line numbers so crash stack traces stay readable (upload mapping.txt to Play Console)
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# kotlinx.serialization: keep generated serializers for @Serializable models (DTOs, navigation routes)
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers @kotlinx.serialization.Serializable class com.tinride.** {
    *** Companion;
    *** INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclasseswithmembers class com.tinride.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Ktor references JVM-only classes that are absent on Android
-dontwarn java.lang.management.**
-dontwarn org.slf4j.**
