plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.tasp.keyboard"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.tasp.keyboard"
        // 26+ (Android 8 Oreo) chosen deliberately: modern-only baseline.
        // Also the version where Notification Channels + foreground service
        // rules became mandatory, so our background-service design and the
        // OS APIs we depend on are aligned from the same floor.
        minSdk = 26
        targetSdk = 37
        versionCode = 37
        versionName = "1.0.36"
    }

    buildFeatures {
        compose = true
        viewBinding = false
        buildConfig = true
        resValues = true
    }

    // AGP 9 built-in Kotlin aligns the Kotlin jvmTarget with compileOptions.
    // (Removed jvmToolchain(21): it clashed with the Java 17 target above.)
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    signingConfigs {
        getByName("debug") {
            // default debug keystore
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            // CI ships release with debug keystore until Play upload key is configured
            signingConfig = signingConfigs.getByName("debug")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
}


dependencies {
    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.lifecycle:lifecycle-service:2.11.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.0")
    implementation("androidx.work:work-runtime-ktx:2.11.2")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")

    // Trust store for paired-device keys — Keystore-backed, not plain prefs
    implementation("androidx.security:security-crypto:1.1.0")

    // Google Play Billing Library 9.x (required for Play updates; digital goods must use Play Billing)
    implementation("com.android.billingclient:billing-ktx:9.1.0")

    // ExploreByTouchHelper — powers TalkBack screen-reader support for the
    // custom Canvas keyboard surface, which had ZERO accessibility support
    // before this. Standard AndroidX helper for "canvas with virtual
    // clickable regions" exactly like KeyboardView.
    implementation("androidx.customview:customview:1.2.0")

    // QR generation for the pairing flow.
    implementation("com.google.zxing:core:3.5.4")

    // CameraX — powers our own scanner screen (custom overlay/branding)
    // instead of launching zxing-android-embedded's default-styled
    // capture Activity. We still use ZXing's core decoder (above), just
    // not its bundled UI.
    implementation("androidx.camera:camera-core:1.7.0")
    implementation("androidx.camera:camera-camera2:1.7.0")
    implementation("androidx.camera:camera-lifecycle:1.7.0")
    implementation("androidx.camera:camera-view:1.7.0")

    // Compose (settings/onboarding UI only — NOT the live keyboard surface,
    // see design notes in KeyboardView.kt for why)
    implementation(platform("androidx.compose:compose-bom:2026.11.01"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.savedstate:savedstate:1.3.3")
    implementation("androidx.savedstate:savedstate-ktx:1.3.3")
    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test:core:1.6.1")
}
