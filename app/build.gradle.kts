plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.bhimanijay.sevenanime"

    compileSdk = 37

    defaultConfig {
        applicationId = "com.bhimanijay.sevenanime"

        minSdk = 23
        targetSdk = 36

        versionCode = 2
        versionName = "2.0"

        testInstrumentationRunner =
            "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField(
            "String",
            "BACKEND_BASE_URL",
            "\"https://7anime-backend.bhimanijay89.workers.dev/\""
        )
        buildConfigField(
            "String",
            "SUPABASE_URL",
            "\"https://rlimmcvdayfekbjstyod.supabase.co\""
        )
        buildConfigField(
            "String",
            "SUPABASE_PUBLISHABLE_KEY",
            "\"sb_publishable_CRDGWovx6YFYpCJ3CUwyFg_RvFLX0rY\""
        )
        buildConfigField(
            "String",
            "ANIME_SKIP_CLIENT_ID",
            "\"\""
        )
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {

    // =====================================================
    // Compose BOM
    // =====================================================

    implementation(
        platform(
            libs.androidx.compose.bom
        )
    )


    // =====================================================
    // AndroidX
    // =====================================================

    implementation(
        libs.androidx.core.ktx
    )

    implementation(
        libs.androidx.lifecycle.runtime.ktx
    )

    implementation(
        libs.androidx.lifecycle.viewmodel.compose
    )

    implementation(
        libs.androidx.activity.compose
    )

    implementation(
        libs.androidx.navigation.compose
    )


    // =====================================================
    // Jetpack Compose
    // =====================================================

    implementation(
        libs.androidx.compose.ui
    )

    implementation(
        libs.androidx.compose.ui.graphics
    )

    implementation(
        libs.androidx.compose.ui.tooling.preview
    )

    implementation(
        libs.androidx.compose.material3
    )

    implementation(
        libs.androidx.compose.material.icons.extended
    )


    // =====================================================
    // Media & Security
    // =====================================================

    implementation(
        libs.androidx.media3.exoplayer
    )

    implementation(
        libs.androidx.media3.exoplayer.hls
    )

    implementation(
        libs.androidx.media3.datasource.okhttp
    )

    implementation(
        libs.androidx.media3.ui
    )

    implementation(
        libs.androidx.security.crypto
    )

    implementation(
        libs.androidx.browser
    )

    implementation(
        libs.androidx.datastore.preferences
    )

    implementation(
        libs.zxing.core
    )


    // =====================================================
    // Image Loading
    // =====================================================

    implementation(
        libs.coil.compose
    )


    // =====================================================
    // Retrofit
    // =====================================================

    implementation(
        libs.retrofit
    )

    implementation(
        libs.retrofit.converter.gson
    )


    // =====================================================
    // OkHttp
    // =====================================================

    implementation(
        libs.okhttp
    )

    implementation(
        libs.okhttp.logging
    )


    // =====================================================
    // Unit Testing
    // =====================================================

    testImplementation(
        libs.junit
    )


    // =====================================================
    // Android Testing
    // =====================================================

    androidTestImplementation(
        platform(
            libs.androidx.compose.bom
        )
    )

    androidTestImplementation(
        libs.androidx.compose.ui.test.junit4
    )

    androidTestImplementation(
        libs.androidx.espresso.core
    )

    androidTestImplementation(
        libs.androidx.junit
    )


    // =====================================================
    // Debug
    // =====================================================

    debugImplementation(
        libs.androidx.compose.ui.test.manifest
    )

    debugImplementation(
        libs.androidx.compose.ui.tooling
    )
}