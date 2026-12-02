import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

// Release signing: a persistent keystore (checked into the repo at keystore/release.keystore,
// with the passwords in keystore.properties) so every release build is signed with the SAME
// key. That's required for Android to treat a new APK as an update to the one already
// installed, rather than a different app it refuses to install over the old one.
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties()
if (keystorePropertiesFile.exists()) {
    keystoreProperties.load(keystorePropertiesFile.inputStream())
}

android {
    namespace = "com.topnotchlock.workorder"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.topnotchlock.workorder"
        minSdk = 26
        targetSdk = 34
        versionCode = 9
        versionName = "1.8"

        // Phones and tablets only (no x86 emulator/Chromebook libraries): much smaller APK.
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            if (keystorePropertiesFile.exists()) {
                storeFile = rootProject.file(keystoreProperties["storeFile"] as String)
                storePassword = keystoreProperties["storePassword"] as String
                keyAlias = keystoreProperties["keyAlias"] as String
                keyPassword = keystoreProperties["keyPassword"] as String
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                it.systemProperty("robolectric.pixelCopyRenderMode", "hardware")
                it.systemProperty("roborazzi.test.record", "true")
                // Optional: point Robolectric at a Maven Central mirror (-ProbolectricRepo=<url>)
                // when Maven Central itself is rate-limited.
                (project.findProperty("robolectricRepo") as String?)?.let { repo ->
                    it.systemProperty("robolectric.dependency.repo.url", repo)
                    it.systemProperty("robolectric.dependency.repo.id", "mirror")
                }
                it.maxHeapSize = "2g"
            }
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            // Post-quantum / X.509 lookup tables from PdfBox's crypto dependency (about 4 MB).
            // Only used for encrypted or signed PDFs, which this app never reads or writes.
            excludes += "/org/bouncycastle/**"
        }
        jniLibs {
            // Store the OCR library compressed inside the APK: roughly halves the download.
            useLegacyPackaging = true
        }
    }
}

dependencies {
    // Core / Compose
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation(platform("androidx.compose:compose-bom:2024.09.03"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    // Window size classes: phone bottom bar vs tablet rail / side navigation
    implementation("androidx.compose.material3:material3-window-size-class")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.8.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")

    // Room (local database: work order history + WO# counter)
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    // ML Kit on-device text recognition (OCR for screenshots / scanned PDFs)
    implementation("com.google.mlkit:text-recognition:16.0.1")

    // PDF text-layer extraction (for digitally-generated vendor PDFs)
    implementation("com.tom-roush:pdfbox-android:2.0.27.0")

    // Coroutines / Play services task interop
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.8.1")

    // Coil for image preview
    implementation("io.coil-kt:coil-compose:2.7.0")

    // EXIF orientation handling for camera/screenshot imports
    implementation("androidx.exifinterface:exifinterface:1.3.7")

    testImplementation("junit:junit:4.13.2")
    // Real org.json implementation for JVM unit tests (Android's own org.json is stubbed out
    // for local unit tests, since it normally only runs on-device).
    testImplementation("org.json:json:20240303")
    // JVM screenshot + behaviour tests of the Compose UI at phone and tablet sizes
    testImplementation("org.robolectric:robolectric:4.13")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.26.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.26.0")
    testImplementation("androidx.test.ext:junit:1.2.1")
    testImplementation("androidx.test:core:1.6.1")
    testImplementation(platform("androidx.compose:compose-bom:2024.09.03"))
    testImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.09.03"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
