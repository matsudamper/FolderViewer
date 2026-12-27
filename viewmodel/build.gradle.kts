plugins {
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.daggerHilt)
    alias(libs.plugins.detekt)
    alias(libs.plugins.ktlint)
}

android {
    namespace = "net.matsudamper.folderviewer.viewmodel"
    compileSdk = libs.versions.androidCompileSdk.get().toInt()
    compileSdkMinor = libs.versions.androidCompileSdkMinor.get().toInt()

    defaultConfig {
        minSdk = 28
    }
}

dependencies {
    implementation(project(":common"))
    implementation(project(":repository"))
    implementation(project(":navigation"))
    implementation(project(":ui"))
    implementation(project(":coil"))

    implementation(libs.androidxCoreKtx)
    implementation(libs.androidxLifecycleRuntimeKtx)
    implementation(libs.androidxLifecycleViewmodelKtx)
    implementation(libs.androidxDocumentfile)
    implementation(libs.hiltAndroid)
    implementation(libs.androidxWorkManagerRuntime)
    implementation(libs.androidxWorkManagerHilt)
    ksp(libs.hiltCompiler)
    ksp(libs.androidxHiltCompiler)

    implementation(libs.androidxNavigation3Runtime)

    implementation(libs.jakartaInject)
    implementation(libs.kotlinxSerializationJson)

    implementation(libs.commonsCompress)

    testImplementation(libs.junit)

    implementation(libs.zstdJni) {
        artifact {
            type = "aar"
        }
    }
    implementation(libs.xz)
}
