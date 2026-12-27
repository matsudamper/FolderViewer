plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.kotlinCompose)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.daggerHilt)
}

android {
    namespace = "net.matsudamper.folderviewer"
    compileSdk = libs.versions.androidCompileSdk.get().toInt()
    compileSdkMinor = libs.versions.androidCompileSdkMinor.get().toInt()

    defaultConfig {
        applicationId = "net.matsudamper.folderviewer"
        minSdk = 28
        targetSdk = 36
        val ciVersion = System.getenv("VERSION")
        versionCode = 1
        versionName = ciVersion ?: "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        val isCI = System.getenv("CI") != null
        if (isCI) {
            create("ci") {
                val keystoreFile = System.getenv("DEBUG_KEYSTORE_FILE")
                requireNotNull(keystoreFile) { "DEBUG_KEYSTORE_FILE environment variable is required in CI" }
                storeFile = rootProject.file(keystoreFile)
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    buildTypes {
        debug {
            val isCI = System.getenv("CI") != null
            if (isCI) {
                signingConfig = signingConfigs.getByName("ci")
            }
        }
        release {
            val isCI = System.getenv("CI") != null
            if (isCI) {
                signingConfig = signingConfigs.getByName("ci")
            }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }
    buildFeatures {
        compose = true
    }
    packaging {
        resources {
            excludes += "META-INF/{AL2.0,LGPL2.1}"
            excludes += "META-INF/INDEX.LIST"
            excludes += "META-INF/*.md"
            excludes += "META-INF/*.properties"
            excludes += "META-INF/native-image/**"
            pickFirsts += "META-INF/license/**"
        }
    }
}

dependencies {
    implementation(project(":common"))
    implementation(project(":navigation"))
    implementation(project(":ui"))
    implementation(project(":repository"))
    implementation(project(":viewmodel"))
    implementation(project(":coil"))
    implementation(project(":textviewer"))

    implementation(libs.androidxCoreKtx)
    implementation(libs.androidxLifecycleRuntimeKtx)
    implementation(libs.androidxActivityCompose)
    implementation(libs.androidxComposeUi)
    implementation(libs.androidxComposeUiGraphics)
    implementation(libs.androidxComposeUiToolingPreview)
    implementation(libs.androidxComposeMaterial3)

    implementation(libs.androidxNavigation3Runtime)
    implementation(libs.androidxNavigation3Ui)
    implementation(libs.androidxLifecycleViewmodelNavigation3)

    implementation(libs.hiltAndroid)
    implementation(libs.hiltLifecycleViewmodelCompose)
    implementation(libs.androidxWorkManagerRuntime)
    implementation(libs.androidxWorkManagerHilt)
    ksp(libs.hiltCompiler)
    implementation(libs.kotlinxSerializationJson)
    implementation(libs.coilCompose)
    implementation(libs.jakartaInject)
    implementation(libs.androidxDocumentfile)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidxJunit)
    androidTestImplementation(libs.androidxComposeUiTestJunit4)
    debugImplementation(libs.androidxComposeUiTooling)
    debugImplementation(libs.androidxComposeUiTestManifest)
}
