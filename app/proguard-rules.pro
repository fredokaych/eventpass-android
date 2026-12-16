# R8/ProGuard rules for the EventPass release build.
# R8 removes unused code and renames what is left; these rules keep the few classes
# that are reached through generated code instead of direct calls.

# --- kotlinx.serialization (used for every @Serializable data class) ---------------
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.fredokaych.eventpass.**$$serializer {
    *;
}
-keepclassmembers class com.fredokaych.eventpass.** {
    *** Companion;
}
-keepclasseswithmembers class com.fredokaych.eventpass.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# --- Supabase / Ktor / coroutines ---------------------------------------------------
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}
-dontwarn org.slf4j.**
