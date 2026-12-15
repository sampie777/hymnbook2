import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

fun computeBaseVersionCode(version: String): Int {
    val (major, minor, patch) = version.substringBefore('-').split('.').map { it.toInt() }.plus(listOf(0, 0)).take(3)
    require(minor < 100 && patch < 100) { "appVersion $version: minor and patch must stay under 100" }
    return major * 10_000 + minor * 100 + patch
}

val versionProps = rootProject.file("version.properties").takeIf { it.exists() }?.let { file ->
    Properties().apply { file.inputStream().use(::load) }
}
val appVersion = versionProps?.getProperty("versionName")?.trim()?.takeIf { it.isNotEmpty() } ?: "2.0.0"

android {
    namespace = "dev.bellville.hymnbook.android"
    compileSdk {
        version = release(libs.versions.android.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        applicationId = "dev.bellville.hymnbook"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = computeBaseVersionCode(appVersion)
        versionName = appVersion
    }

    buildFeatures {
        compose = true
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    testOptions.unitTests.isIncludeAndroidResources = true

    lint {
        abortOnError = true
        warningsAsErrors = false
        checkReleaseBuilds = false
        ignoreTestSources = true
    }
}

dependencies {
    implementation(projects.shared.ui)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.koin.core)
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)
    testImplementation(libs.junit4)
    testImplementation(libs.kotlin.test)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.compose.ui.test.junit4)
}

apply(from = rootProject.file("gradle/robolectric.gradle.kts"))

tasks.withType<Test>().configureEach {
    maxParallelForks = (Runtime.getRuntime().availableProcessors() / 2).coerceIn(1, 4)
}
