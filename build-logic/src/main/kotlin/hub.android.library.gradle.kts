import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Convention for shared Android libraries under libs/.
plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}

android {
    compileSdk = HubSdk.COMPILE
    defaultConfig {
        minSdk = HubSdk.MIN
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
