// Top-level build file. Plugin versions are declared in gradle/libs.versions.toml.
// Note: AGP 9 has built-in Kotlin support, so there is no `kotlin.android` plugin here.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}
