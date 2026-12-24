import org.jetbrains.compose.desktop.application.dsl.TargetFormat

// Tinride Admin: a desktop app (macOS, Windows, Linux) for the backend's admin API. Never a dependency of
// composeApp, so none of this ships in the store builds.
plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.jetbrains.kotlin.serialization)
}

kotlin {
    jvm()

    sourceSets {
        jvmMain.dependencies {
            implementation(projects.shared)

            implementation(compose.desktop.currentOs)
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(libs.material.icons)
            implementation(libs.kotlinx.coroutines.swing)

            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.okhttp)
            implementation(libs.ktor.client.negotiator)
            implementation(libs.ktor.client.json)
            implementation(libs.kotlinx.serialization.json)

            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor)
        }
        jvmTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

// -PadminBaseUrl=http://localhost:8080 points the app at a local backend
val adminBaseUrl = findProperty("adminBaseUrl") as String?

compose.desktop {
    application {
        mainClass = "com.tinride.admin.MainKt"

        adminBaseUrl?.let { jvmArgs("-Dtinride.admin.baseUrl=$it") }

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "Tinride Admin"
            packageVersion = "1.0.0"
            // The installer ships its own Java with only these modules (./gradlew :adminDesktop:suggestRuntimeModules);
            // java.prefs holds AdminConfig's device id and last phone number
            modules("java.instrument", "java.management", "java.prefs", "jdk.unsupported")

            macOS {
                bundleID = "com.tinride.admin"
            }
        }
    }
}

// Android Studio's run button starts hotRunJvm (Compose Hot Reload), which doesn't get the application's jvmArgs
tasks.withType<JavaExec>().matching { it.name == "hotRunJvm" }.configureEach {
    adminBaseUrl?.let { systemProperty("tinride.admin.baseUrl", it) }
}
