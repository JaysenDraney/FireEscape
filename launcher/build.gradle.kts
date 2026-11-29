plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "org.fireescape.launcher"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "org.fireescape.launcher"
        minSdk = 28
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    // The release workflow sets TEST_BUILD_TYPE=release so the L4 suite runs against
    // the signed release build (connectedReleaseAndroidTest).
    testBuildType = if (System.getenv("TEST_BUILD_TYPE") == "release") "release" else "debug"

    // Alpha signing comes from CI secrets via env; the key never lives in the repo.
    signingConfigs {
        create("alpha") {
            val keystore = System.getenv("ALPHA_KEYSTORE_PATH")
            if (keystore != null) {
                storeFile = file(keystore)
                storePassword = System.getenv("ALPHA_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("ALPHA_KEY_ALIAS")
                keyPassword = System.getenv("ALPHA_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (System.getenv("ALPHA_KEYSTORE_PATH") != null) {
                signingConfig = signingConfigs.getByName("alpha")
            }
        }
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

kotlin {
    jvmToolchain(17)
}

roborazzi {
    // Reference images are committed (ADR 0002).
    outputDir.set(file("src/screenshots"))
    // Comparison images are build output, uploaded by CI (ADR 0003).
    @OptIn(com.github.takahirom.roborazzi.ExperimentalRoborazziApi::class)
    compare {
        outputDir.set(file("build/outputs/screenshots_comparison"))
    }
}

dependencies {
    implementation(project(":core-model"))
    implementation(project(":plugin-api"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.activity.compose)
    implementation(libs.tv.material)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.ui)

    testImplementation(libs.junit)
    testImplementation(libs.org.json)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.junit.rule)
    debugImplementation(libs.compose.ui.test.manifest)

    androidTestImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(project(":conformance-kit"))
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
}
