import com.android.build.api.dsl.ApplicationExtension

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    // Plugin 'org.jetbrains.kotlin.android' telah dihapus sepenuhnya!
    // Mulai AGP 9.0+, Kotlin otomatis dikompilasi oleh AGP secara built-in.
}

// Menggunakan ApplicationExtension secara eksplisit
extensions.configure<ApplicationExtension> {
    namespace = "com.example.bantu_in"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.bantu_in"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.constraintlayout)

    // PUSTAKA DASAR ANDROID (Wajib Ada)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)

    // PUSTAKA RETROFIT & GSON (Koneksi Server VPS & OpenRouteService)
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.10.0")
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.material)

    // PUSTAKA CHAT
    implementation("io.socket:socket.io-client:2.1.0")

    // PUSTAKA SCAN QR CODE (QRIS)
    implementation("com.journeyapps:zxing-android-embedded:4.3.0")
    implementation("com.google.zxing:core:3.4.1")

    // PUSTAKA OPENSTREETMAP (100% GRATIS SELAMANYA)
    implementation("org.osmdroid:osmdroid-android:6.1.18")

    // PUSTAKA GPS DARI GOOGLE PLAY SERVICES
    implementation("com.google.android.gms:play-services-location:21.0.1")

    // PUSTAKA PENGUJIAN (Bawaan)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}