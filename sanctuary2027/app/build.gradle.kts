plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa"
    compileSdk = 36

    defaultConfig {
        applicationId = "app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa"
        minSdk = 23
        targetSdk = 36
        versionCode = 10
        versionName = "2027"
        manifestPlaceholders["admobAppId"] = providers.gradleProperty("ADMOB_APP_ID")
            .getOrElse("ca-app-pub-3940256099942544~3347511713")
        buildConfigField(
            "String",
            "ADMOB_BANNER_ID",
            "\"${providers.gradleProperty("ADMOB_BANNER_ID").getOrElse("ca-app-pub-3940256099942544/6300978111")}\""
        )
        buildConfigField(
            "String",
            "ADMOB_INTERSTITIAL_ID",
            "\"${providers.gradleProperty("ADMOB_INTERSTITIAL_ID").getOrElse("ca-app-pub-3940256099942544/1033173712")}\""
        )
        buildConfigField(
            "String",
            "ADMOB_REWARDED_ID",
            "\"${providers.gradleProperty("ADMOB_REWARDED_ID").getOrElse("ca-app-pub-3940256099942544/5224354917")}\""
        )
        buildConfigField(
            "String",
            "ADMOB_NATIVE_ID",
            "\"${providers.gradleProperty("ADMOB_NATIVE_ID").getOrElse("ca-app-pub-3940256099942544/2247696110")}\""
        )
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }

    signingConfigs {
        create("release") {
            storeFile = file("../signingKey.keystore")
            storePassword = "qgKvGzFOE86o"
            keyAlias = "my-key-alias"
            keyPassword = "qgKvGzFOE86o"
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.constraintlayout:constraintlayout:2.2.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:2.8.7")
    implementation("androidx.navigation:navigation-fragment-ktx:2.8.5")
    implementation("androidx.navigation:navigation-ui-ktx:2.8.5")
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    implementation("com.google.code.gson:gson:2.11.0")
    implementation("com.google.android.gms:play-services-ads:23.6.0")
}
