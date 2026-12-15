plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    android {
        namespace = "dev.bellville.hymnbook.designsystem"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
        withHostTest { isIncludeAndroidResources = true }
        // The bundled Geist fonts live in res/font (license: GEIST-OFL.txt).
        androidResources { enable = true }
    }
    jvm()

    sourceSets {
        jvmMain {
            // The same Geist files, loaded from the classpath.
            resources.srcDir("src/androidMain/res/font")
        }
        commonMain.dependencies {
            api(libs.compose.runtime)
            api(libs.compose.foundation)
            api(libs.compose.ui)
            api(libs.compose.unstyled)
            api(libs.icons.lucide)
            implementation(libs.compose.ui.tooling.preview)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        getByName("androidHostTest").dependencies {
            implementation(libs.junit4)
            implementation(libs.robolectric)
            implementation(libs.compose.ui.test.junit4)
        }
    }
}

apply(from = rootProject.file("gradle/robolectric.gradle.kts"))

tasks.matching { it.name == "lintAnalyzeAndroidHostTest" }.configureEach { enabled = false }
