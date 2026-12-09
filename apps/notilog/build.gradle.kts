plugins {
    id("hub.android.application")
}

android {
    namespace = "io.github.unusul.hub.notilog"
    defaultConfig {
        applicationId = "io.github.unusul.hub.notilog"
    }
    testOptions {
        unitTests.all { it.useJUnitPlatform() }
    }
}

dependencies {
    implementation(project(":libs:notifications"))
    implementation(project(":libs:ui"))
    implementation(project(":libs:update"))
    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
