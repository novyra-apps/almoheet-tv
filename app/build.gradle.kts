plugins {
    alias(libs.plugins.android.application)
    id("com.google.gms.google-services")
    id("com.google.firebase.crashlytics")
}

android {
    namespace = "com.almoheet.tv"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.almoheet.tv"
        minSdk = 26
        targetSdk = 37
        versionCode = 29
        versionName = "2.9"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        // The release keystore is never committed. Point ALMOHEET_KEYSTORE at it
        // (and set ALMOHEET_STORE_PASS / ALMOHEET_KEY_ALIAS / ALMOHEET_KEY_PASS).
        val ksPath = System.getenv("ALMOHEET_KEYSTORE")
        if (ksPath != null) {
            create("release") {
                storeFile = file(ksPath)
                storePassword = System.getenv("ALMOHEET_STORE_PASS")
                keyAlias = System.getenv("ALMOHEET_KEY_ALIAS") ?: "almoheet"
                keyPassword = System.getenv("ALMOHEET_KEY_PASS")
            }
        }
    }

    buildTypes {
        release {
            if (System.getenv("ALMOHEET_KEYSTORE") != null) {
                signingConfig = signingConfigs.getByName("release")
            }
            optimization {
                enable = false
            }
        }
    }
    buildFeatures {
        buildConfig = true
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }
}

dependencies {
    implementation(platform("com.google.firebase:firebase-bom:35.3.0"))
    implementation("com.google.firebase:firebase-crashlytics")
    implementation("com.google.firebase:firebase-messaging")
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.exoplayer.hls)
    implementation(libs.androidx.media3.exoplayer.dash)
    implementation("androidx.media3:media3-datasource-okhttp:1.11.1")
    implementation(libs.androidx.media3.ui)
    implementation(libs.coil)
    implementation(libs.okhttp)
    implementation(libs.newpipe.extractor)
    coreLibraryDesugaring(libs.desugar.jdk.libs.nio)
    testImplementation(libs.junit)
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test:core:1.6.1")
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}
