plugins {
    id("hub.android.application")
}

android {
    namespace = "io.github.unusul.hub.notilog"
    defaultConfig {
        applicationId = "io.github.unusul.hub.notilog"
    }
}

dependencies {
    implementation(project(":libs:notifications"))
    implementation(project(":libs:ui"))
    implementation(project(":libs:update"))
}
