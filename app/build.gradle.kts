plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

/* Settings come from environment variables (GitHub secrets/variables) or ~/.gradle/gradle.properties.
   Nothing secret is stored in this repository. */
fun setting(name: String): String =
    // GitHub passes an empty string for a secret/variable that isn't set, so blank counts as "not set"
    (System.getenv(name)?.takeIf { it.isNotBlank() } ?: (project.findProperty(name) as String?) ?: "").trim()

fun asJavaString(v: String) = "\"" + v.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

val runNumber = setting("GITHUB_RUN_NUMBER").toIntOrNull() ?: 1

android {
    namespace = "com.sofrechi.app"
    compileSdk = 35

    defaultConfig {
        // The application id is permanent once the app is on Cafe Bazaar.
        applicationId = "com.sofrechi.app"
        minSdk = 24
        targetSdk = 35
        // Every GitHub build gets a higher version code, which Cafe Bazaar requires for each upload.
        versionCode = runNumber
        versionName = "1.0.$runNumber"

        // Cafe Bazaar developer panel → your app → In-app payments → RSA key. Empty = payments not live yet.
        buildConfigField("String", "BAZAAR_RSA", asJavaString(setting("BAZAAR_RSA")))
        // Where the weekly prices.json is hosted (must be reachable inside Iran). Empty = use the prices bundled in the app.
        buildConfigField("String", "PRICES_URL", asJavaString(setting("PRICES_URL")))
        // Assistant server in Iran. Empty = the assistant is hidden.
        buildConfigField("String", "AI_URL", asJavaString(setting("AI_URL")))
    }

    signingConfigs {
        create("release") {
            val ks = setting("SOFREH_KEYSTORE")
            if (ks.isNotEmpty() && file(ks).exists()) {
                storeFile = file(ks)
                storePassword = setting("SOFREH_KEYSTORE_PASSWORD")
                keyAlias = setting("SOFREH_KEY_ALIAS").ifEmpty { "sofrechi" }
                keyPassword = setting("SOFREH_KEY_PASSWORD").ifEmpty { setting("SOFREH_KEYSTORE_PASSWORD") }
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            val rel = signingConfigs.getByName("release")
            if (rel.storeFile != null) signingConfig = rel
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-test"
        }
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }

    androidResources {
        // keep webp/woff2 files exactly as they are
        noCompress += listOf("webp", "woff2")
    }
}

dependencies {
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("androidx.webkit:webkit:1.12.1")
    implementation("com.github.cafebazaar.Poolakey:poolakey:2.3.0")
}
