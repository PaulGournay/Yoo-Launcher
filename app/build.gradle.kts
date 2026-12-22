plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

val secrets = listOf("YOO_STORE_FILE", "YOO_STORE_PASSWORD", "YOO_KEY_ALIAS", "YOO_KEY_PASSWORD")
    .associateWith { providers.gradleProperty(it).orNull }
val missingSecret = secrets.filterValues { it == null }.keys.firstOrNull()

android {
    namespace = "com.perso.launcher"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.perso.launcher"
        minSdk = 33
        targetSdk = 35
        versionCode = 24
        versionName = "0.8.10"
    }

    signingConfigs {
        if (missingSecret == null) create("release") {
            storeFile = file(secrets.getValue("YOO_STORE_FILE")!!)
            storePassword = secrets.getValue("YOO_STORE_PASSWORD")
            keyAlias = secrets.getValue("YOO_KEY_ALIAS")
            keyPassword = secrets.getValue("YOO_KEY_PASSWORD")
        }
    }

    flavorDimensions += "distrib"
    productFlavors {
        create("github") {
            dimension = "distrib"
            signingConfig = signingConfigs.findByName("release")
        }
        create("complet") {
            dimension = "distrib"
            signingConfig = signingConfigs.findByName("release")
        }
        create("fdroid") {
            dimension = "distrib"
            signingConfig = signingConfigs.findByName("release")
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

val sharedSources = mapOf(
    "github" to listOf("updater"),
    "complet" to listOf("lecteur", "updater"),
    "fdroid" to listOf("lecteur"),
)

androidComponents {
    onVariants { variant ->
        sharedSources.getValue(variant.flavorName!!).forEach { set ->
            variant.sources.java!!.addStaticSourceDirectory("src/$set/java")
            variant.sources.manifests.addStaticManifestFile("src/$set/AndroidManifest.xml")
        }
    }
}

if (missingSecret != null) {
    tasks.matching { it.name == "preGithubReleaseBuild" || it.name == "preCompletReleaseBuild" }.configureEach {
        doFirst { throw GradleException("Propriété $missingSecret absente de ~/.gradle/gradle.properties : impossible de signer la release") }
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
