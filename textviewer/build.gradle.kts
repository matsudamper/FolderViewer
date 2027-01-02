plugins {
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.kotlinCompose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.daggerHilt)
}

android {
    namespace = "net.matsudamper.folderviewer.textviewer"
    compileSdk = libs.versions.androidCompileSdk.get().toInt()
    compileSdkMinor = libs.versions.androidCompileSdkMinor.get().toInt()

    defaultConfig {
        minSdk = 28
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(project(":ui"))

    implementation(libs.androidxCoreKtx)
    implementation(libs.androidxLifecycleRuntimeKtx)
    implementation(libs.androidxLifecycleViewmodelKtx)
    implementation(libs.androidxLifecycleViewmodelCompose)
    implementation(libs.androidxActivityCompose)
    implementation(libs.androidxComposeUi)
    implementation(libs.androidxComposeUiGraphics)
    implementation(libs.androidxComposeUiToolingPreview)
    implementation(libs.androidxComposeMaterial3)
    implementation(libs.androidxComposeFoundation)
    implementation(libs.androidxDatastorePreferences)

    implementation(libs.hiltAndroid)
    implementation(libs.hiltLifecycleViewmodelCompose)
    ksp(libs.hiltCompiler)

    debugImplementation(libs.androidxComposeUiTooling)
    debugImplementation(libs.androidxComposeUiTestManifest)
    testImplementation(libs.junit)
}
