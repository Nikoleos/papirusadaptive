import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Signing comes from keystore.properties (local) or KEYSTORE_* variables (CI); never from the repository.
val signing = Properties().apply {
    rootProject.file("keystore.properties").takeIf { it.exists() }?.inputStream()?.use(::load)
}
fun secret(name: String, env: String): String? = signing.getProperty(name) ?: providers.environmentVariable(env).orNull

android {
    namespace = "io.github.nikoleos.papirusadaptive"
    compileSdk { version = release(37) { minorApiLevel = 2 } }

    defaultConfig {
        applicationId = "io.github.nikoleos.papirusadaptive"
        minSdk = 26
        targetSdk = 37
        versionCode = 100
        versionName = "3.0.0"
        // Donation page. Empty hides every donation button, as a Play Store build needs.
        buildConfigField("String", "DONATE_URL", "\"${providers.gradleProperty("donateUrl").getOrElse("")}\"")
    }

    // Google's encrypted dependency list is opaque: F-Droid refuses it in an APK.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    val storePath = secret("storeFile", "KEYSTORE_FILE")
    if (storePath != null) {
        signingConfigs.create("release") {
            storeFile = rootProject.file(storePath)
            storePassword = secret("storePassword", "KEYSTORE_PASSWORD")
            keyAlias = secret("keyAlias", "KEY_ALIAS")
            keyPassword = secret("keyPassword", "KEY_PASSWORD")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            // Launchers look icons up by name: resources must be neither removed nor renamed.
            isShrinkResources = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions.unitTests.isIncludeAndroidResources = true
    buildFeatures.compose = true
    buildFeatures.buildConfig = true
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.core.ktx)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
}
