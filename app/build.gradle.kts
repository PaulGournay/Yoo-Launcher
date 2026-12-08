plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.perso.launcher"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.perso.launcher"
        minSdk = 33
        targetSdk = 35
        versionCode = 12
        versionName = "0.7.3"
    }

    signingConfigs {
        create("release") {
            fun secret(name: String) = providers.gradleProperty(name).orNull
                ?: throw GradleException("Propriété $name absente de ~/.gradle/gradle.properties : impossible de signer la release")
            storeFile = file(secret("YOO_STORE_FILE"))
            storePassword = secret("YOO_STORE_PASSWORD")
            keyAlias = secret("YOO_KEY_ALIAS")
            keyPassword = secret("YOO_KEY_PASSWORD")
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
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
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.androidx.palette)
}
