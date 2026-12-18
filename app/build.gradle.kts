import java.util.Properties

plugins {
    id("com.android.application")
}

// The webhook URL is a secret: it lives in local.properties (not in git).
val localProps = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}
val webhookUrl: String = localProps.getProperty("eye.webhookUrl", "")

android {
    namespace = "com.ababilx.guard"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.ababilx.guard"
        minSdk = 31
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        buildConfigField("String", "WEBHOOK_URL", "\"$webhookUrl\"")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // Real phones are ARM; leaving out x86 halves the TLS library's native code.
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
    }

    // Release key + password also live in local.properties (not in git).
    signingConfigs {
        create("release") {
            storeFile = localProps.getProperty("eye.keystore")?.let { rootProject.file(it) }
            storePassword = localProps.getProperty("eye.keystorePassword")
            keyAlias = "eye"
            keyPassword = localProps.getProperty("eye.keystorePassword")
        }
    }

    buildTypes {
        // Release is not debuggable: nobody can attach a debugger and read the vault.
        // Debug/test builds install beside the real Eye and never touch its data.
        getByName("debug") {
            applicationIdSuffix = ".debug"
        }
        getByName("release") {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
        }
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    // On-phone setup of the system access log: pair with the phone's own Wireless debugging
    // and run one `pm grant`, no computer needed.
    implementation("com.github.MuntashirAkon:libadb-android:3.1.1")
    implementation("org.conscrypt:conscrypt-android:2.5.3")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
}

// Test libraries ask for a beta annotation build; use the stable one we have.
configurations.configureEach {
    resolutionStrategy.force("androidx.annotation:annotation:1.9.1", "androidx.annotation:annotation-jvm:1.9.1")
}
