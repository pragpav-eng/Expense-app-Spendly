import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

// Upload key lives OUTSIDE the repo. Point to it with keystore.properties (git-ignored) or
// SPENDLY_KEYSTORE_PROPERTIES. Without it, release builds fall back to the debug key (local use only).
val keystoreProps = Properties().apply {
    val path = System.getenv("SPENDLY_KEYSTORE_PROPERTIES") ?: "C:/Android/keys/keystore.properties"
    val f = rootProject.file("keystore.properties").takeIf { it.exists() } ?: file(path)
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "com.spendly.app"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        // Permanent once published on Play. ("namespace" above is only the internal code package.)
        applicationId = "com.pana.expensetracker"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("boolean", "SMS_AUTO_DETECT", "false") // flavors below override this
    }

    signingConfigs {
        if (keystoreProps.containsKey("storeFile")) {
            create("upload") {
                storeFile = file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    // Two distributions from one codebase:
    //  play → Google Play. No SMS permissions at all (Play's SMS policy). Share-to-Spendly + CSV import instead.
    //  full → "Spendly+" APK for side-loading, with automatic bank-SMS detection. Separate app id.
    // PANA_PREVIEW=1 (used only to render Compose previews / store screenshots): the preview tool
    // needs a plain "debug" variant, so skip the flavors for that run. Normal builds are unaffected.
    if (System.getenv("PANA_PREVIEW") != "1") {
    flavorDimensions += "dist"
    productFlavors {
        create("play") {
            dimension = "dist"
            buildConfigField("boolean", "SMS_AUTO_DETECT", "false")
        }
        create("full") {
            dimension = "dist"
            applicationIdSuffix = ".plus"
            versionNameSuffix = "-plus"
            buildConfigField("boolean", "SMS_AUTO_DETECT", "true")
        }
    }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("upload") ?: signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.navigation.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.sqlite.ktx)
    implementation(libs.sqlcipher.android)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.reorderable)

    testImplementation(libs.junit)
}
