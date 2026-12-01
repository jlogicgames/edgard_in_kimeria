pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
        google()
    }
}

rootProject.name = "edgard-in-kimeria"

include("core", "lwjgl3", "web")

// The Android app (D178) is opt-in: ./gradlew :android:assembleDebug -PwithAndroid. Without the property no other build
// fetches the Android Gradle plugin or needs an Android SDK, even on a machine that has one (CI runners do).
val withAndroid = providers.gradleProperty("withAndroid").orNull.let { it != null && it != "false" }
if (withAndroid) {
    // The SDK is found where the Android Gradle plugin looks for it.
    val inLocalProperties = file("local.properties").takeIf { it.isFile }
        ?.let { properties -> java.util.Properties().apply { properties.inputStream().use { load(it) } }.getProperty("sdk.dir") }
    val sdk = inLocalProperties ?: System.getenv("ANDROID_HOME") ?: System.getenv("ANDROID_SDK_ROOT")
    if (sdk.isNullOrBlank() || !file(sdk).isDirectory) {
        throw GradleException("-PwithAndroid needs an Android SDK: name it with sdk.dir in local.properties or with ANDROID_HOME (found: $sdk)")
    }
    include("android")
} else if (gradle.startParameter.taskNames.any { it.removePrefix(":").startsWith("android:") }) {
    throw GradleException("The Android app is opt-in: add -PwithAndroid, for example ./gradlew :android:assembleDebug -PwithAndroid")
}
