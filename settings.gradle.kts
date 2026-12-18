pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        // libadb-android and sun-security-android are published here.
        maven { url = uri("https://jitpack.io") }
    }
}
rootProject.name = "eye"
include(":app")
