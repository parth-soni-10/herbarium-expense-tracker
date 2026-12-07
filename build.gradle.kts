plugins {
    id("com.android.application") version "8.7.3" apply false
    id("com.android.test") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
    id("com.google.devtools.ksp") version "2.0.21-1.0.28" apply false
    id("androidx.baselineprofile") version "1.3.4" apply false
}

// Convenience aliases so the documented `./gradlew assembleRelease` works from the root.
tasks.register("assembleDebug") {
    group = "build"
    dependsOn(":app:assembleDebug")
}

tasks.register("assembleRelease") {
    group = "build"
    dependsOn(":app:assembleRelease")
}

tasks.register("bundleRelease") {
    group = "build"
    dependsOn(":app:bundleRelease")
}
