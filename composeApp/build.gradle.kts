import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// The phone app: Android and iOS from one Compose Multiplatform codebase (commonMain), with platform code in
// androidMain and iosMain. Xcode builds it through iosApp/ (the ComposeApp framework).
plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.ksp)
    alias(libs.plugins.jetbrains.kotlin.serialization)
    alias(libs.plugins.androidx.room)
    // Reads composeApp/google-services.json (Firebase; not committed)
    alias(libs.plugins.googleServices)
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    sourceSets {
        all {
            languageSettings.optIn("kotlinx.cinterop.ExperimentalForeignApi")
        }

        androidMain.dependencies {
            implementation(compose.preview)
            implementation(libs.androidx.activity.compose)
            implementation(libs.ktor.client.okhttp)
            implementation(libs.koin.android)
            // Google maps and the phone's location (the iOS app uses Google's Maps SDK through Swift)
            implementation(libs.maps.compose)
            implementation(libs.play.services.location)
            // Push notifications
            implementation(project.dependencies.platform(libs.firebase.bom))
            implementation(libs.firebase.messaging)
        }

        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }

        commonMain.dependencies {
            implementation(projects.shared)
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation(compose.components.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.androidx.lifecycle.viewmodel)

            // Dependency injection: Koin with annotations (KSP generates the module)
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.koin.compose.viewmodel.navigation)
            api(libs.koin.annotations)

            // Networking: Ktor with kotlinx.serialization
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.auth)
            implementation(libs.ktor.client.json)
            implementation(libs.ktor.client.negotiator)
            implementation(libs.ktor.client.logging)
            implementation(libs.kotlinx.serialization.json)

            implementation(libs.jetbrains.compose.navigation)
            implementation(libs.material.icons)
            // QR scanning of driver ID cards (spec 27); CameraX + ML Kit on Android, AVFoundation on iOS
            implementation(libs.easyqrscan)
            // QR codes we show: the park gate plaque (16), the driver ID card (38)
            implementation(libs.qrose)
            // Images from URLs
            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor)
            // Online / offline
            implementation(libs.konnectivity)
            // Encrypted key-value storage (Keystore / Keychain)
            implementation(libs.vault)
            // Local database
            implementation(libs.androidx.room.runtime)
            implementation(libs.androidx.sqlite.bundled)
            // Permissions and file pickers
            api(libs.moko.permissions)
            api(libs.moko.permissions.compose)
            implementation(libs.moko.permissions.location)
            implementation(libs.moko.permissions.notifications)
            implementation(libs.filekit.dialogs.compose)
            implementation(libs.kotlinx.datetime)
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
        }
    }

    // Koin's generated module, compiled for every platform
    sourceSets.named("commonMain").configure {
        kotlin.srcDir("build/generated/ksp/metadata/commonMain/kotlin")
    }
}

// The Android maps key ("Maps SDK for Android", restricted to com.tinride and its signing certificate): MAPS_API_KEY
// in local.properties, which isn't committed. Empty: the app shows its drawn map instead.
val mapsApiKey: String = rootProject.file("local.properties").takeIf { it.exists() }
    ?.readLines()?.firstOrNull { it.startsWith("MAPS_API_KEY=") }?.substringAfter("=")?.trim().orEmpty()

android {
    namespace = "com.tinride"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        manifestPlaceholders["MAPS_API_KEY"] = mapsApiKey
        buildConfigField("boolean", "MAPS_ENABLED", (mapsApiKey.isNotBlank()).toString())
        applicationId = "com.tinride"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0.0"
    }
    buildFeatures {
        // BuildConfig.VERSION_CODE: the build number sent for force update; BuildConfig.DEBUG picks staging
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

ksp {
    arg("KOIN_USE_COMPOSE_VIEWMODEL", "true")
    arg("KOIN_CONFIG_CHECK", "true")
}

dependencies {
    debugImplementation(compose.uiTooling)
    add("kspCommonMainMetadata", libs.koin.ksp.compiler)
    add("kspAndroid", libs.androidx.room.compiler)
    add("kspIosSimulatorArm64", libs.androidx.room.compiler)
    add("kspIosArm64", libs.androidx.room.compiler)
}

room {
    schemaDirectory("$projectDir/schemas")
}

// Every platform's KSP (Room) runs after the common one (Koin), whose output it compiles
tasks.matching { it.name.startsWith("ksp") && it.name != "kspCommonMainKotlinMetadata" }
    .configureEach {
        dependsOn("kspCommonMainKotlinMetadata")
    }
