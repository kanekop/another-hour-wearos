plugins {
    id("com.android.application")
}

android {
    namespace = "com.kaneko.anotherhour.watchface"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.kaneko.anotherhour.watchface"
        minSdk = 33  // Watch Face Format v1 requires Wear OS 4 (API 33)
        targetSdk = 34
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            // Beta is distributed via GitHub Release + sideload only,
            // so the debug key is used until a real release keystore exists.
            signingConfig = signingConfigs.getByName("debug")
        }
    }
}
