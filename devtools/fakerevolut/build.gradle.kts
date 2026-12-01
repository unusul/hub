// Test tool: posts notifications as package com.revolut.revolut so Notify Hub can be tried
// on an emulator. Local only (see settings.gradle.kts); never install it next to the real Revolut.
plugins {
    id("hub.android.application")
}

android {
    namespace = "io.github.unusul.hub.fakerevolut"
    defaultConfig {
        applicationId = "com.revolut.revolut"
    }
}
