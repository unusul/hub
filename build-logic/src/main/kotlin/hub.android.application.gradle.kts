import org.gradle.api.plugins.BasePluginExtension
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Convention for apps under apps/: SDK levels, versioning from the CI run number,
// release signing from environment variables (set by the CI workflow from repo secrets).
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val buildNumber = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1
val keystorePath: String? = System.getenv("HUB_KEYSTORE_FILE")

android {
    compileSdk = HubSdk.COMPILE
    defaultConfig {
        minSdk = HubSdk.MIN
        targetSdk = HubSdk.TARGET
        versionCode = buildNumber
        versionName = "0.1.$buildNumber"
    }
    signingConfigs {
        if (keystorePath != null) {
            create("hub") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("HUB_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("HUB_KEY_ALIAS")
                keyPassword = System.getenv("HUB_KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("hub") ?: signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = HubSdk.JAVA
        targetCompatibility = HubSdk.JAVA
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

// APK files are named after the module, e.g. notilog-release.apk
extensions.configure<BasePluginExtension> {
    archivesName.set(project.name)
}
