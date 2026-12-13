plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

// Folder "Plan żywienia – dane aplikacji" na Dysku Google (właścicielka: Sandra).
val driveFolderId = "1TRMwoCQPgKjS9gqo3ZZdK_SiW-5t19FC"
// Klucz API Google Drive – z sekretu repozytorium DRIVE_API_KEY (GitHub Actions).
val driveApiKey = System.getenv("DRIVE_API_KEY") ?: ""
// Arkusz „Plan żywienia – wspólne” (Google Apps Script, od 1.0.10): uwagi, oceny, wspólne odhaczanie.
// Pusty URL = funkcje wyłączone (uwagi idą e-mailem, odhaczenia tylko na telefonie).
val arkuszUrl = ""
// Hasło wspólne ze skryptem (stała TOKEN w Kod.gs). Nie chroni danych przed kimś, kto rozpakuje APK – tylko przed przypadkowymi wpisami.
val arkuszToken = "c2d2aa99cfab3344fd468c885b312803"
val keystorePassword: String? = System.getenv("KEYSTORE_PASSWORD")?.takeIf { it.isNotBlank() }

android {
    namespace = "pl.rodzina.planzywienia"
    compileSdk = 35

    defaultConfig {
        applicationId = "pl.rodzina.planzywienia"
        minSdk = 26
        targetSdk = 35
        versionCode = (System.getenv("VERSION_CODE") ?: "1").toInt()
        versionName = "1.0." + (System.getenv("VERSION_CODE") ?: "0")
        buildConfigField("String", "DRIVE_FOLDER_ID", "\"$driveFolderId\"")
        buildConfigField("String", "DRIVE_API_KEY", "\"$driveApiKey\"")
        buildConfigField("String", "ARKUSZ_URL", "\"$arkuszUrl\"")
        buildConfigField("String", "ARKUSZ_TOKEN", "\"$arkuszToken\"")
    }

    signingConfigs {
        create("release") {
            storeFile = rootProject.file("keystore/planzywienia.p12")
            storeType = "pkcs12"
            storePassword = keystorePassword
            keyAlias = "planzywienia"
            keyPassword = keystorePassword
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = if (keystorePassword != null) signingConfigs.getByName("release")
            else signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
}
