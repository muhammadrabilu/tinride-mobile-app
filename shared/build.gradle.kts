import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Code used by both the phone app (composeApp: Android + iOS) and the desktop admin app (jvm): the theme and fonts,
// the API envelope and shared models. Only move code here that both need; phone-only code stays in composeApp.
plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.jetbrains.kotlin.serialization)
    alias(libs.plugins.android.lint)
}

kotlin {
    androidLibrary {
        // Its own namespace: composeApp already uses com.tinride
        namespace = "com.tinride.shared"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()

        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }

        // Packs the fonts in composeResources into the Android build
        androidResources.enable = true
    }

    // Same iOS targets as composeApp. No framework of its own: Xcode gets this code through composeApp's framework.
    iosArm64()
    iosSimulatorArm64()

    // The desktop admin app
    jvm()

    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
            // The shared components (back button, chips) use it; both apps already depend on it
            implementation(libs.material.icons)

            implementation(libs.ktor.client.core)
            implementation(libs.kotlinx.serialization.json)
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

// The fonts' Res class is public so composeApp and adminDesktop can use them too
compose.resources {
    publicResClass = true
    packageOfResClass = "com.tinride.shared.resources"
}
