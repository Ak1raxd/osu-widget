import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun String.asBuildConfigString(): String =
    "\"" + replace("\\", "\\\\").replace("\"", "\\\"") + "\""

val osuApiBase: String =
    (project.findProperty("osuApiBase") as String?)
        ?: localProps.getProperty("osu.apiBase")
        ?: "https://osu-widget-api.example.workers.dev"

val osuClientId: String =
    localProps.getProperty("osu.clientId") ?: System.getenv("OSU_CLIENT_ID") ?: ""
val osuClientSecret: String =
    localProps.getProperty("osu.clientSecret") ?: System.getenv("OSU_CLIENT_SECRET") ?: ""

val releaseStoreFile: String? =
    localProps.getProperty("release.storeFile")?.takeIf { it.isNotBlank() }
val hasReleaseKeystore: Boolean =
    releaseStoreFile != null && file(releaseStoreFile).exists()

android {
    namespace = "com.akira.osuwidget"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.akira.osuwidget"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
        buildConfigField("String", "API_BASE_URL", osuApiBase.asBuildConfigString())
        buildConfigField("String", "OSU_CLIENT_ID", osuClientId.asBuildConfigString())
        buildConfigField("String", "OSU_CLIENT_SECRET", osuClientSecret.asBuildConfigString())
    }

    signingConfigs {
        if (hasReleaseKeystore) {
            create("release") {
                storeFile = file(releaseStoreFile!!)
                storePassword = localProps.getProperty("release.storePassword")
                keyAlias = localProps.getProperty("release.keyAlias")
                keyPassword = localProps.getProperty("release.keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            buildConfigField("String", "OSU_CLIENT_ID", "\"\"")
            buildConfigField("String", "OSU_CLIENT_SECRET", "\"\"")
            if (hasReleaseKeystore) {
                signingConfig = signingConfigs.getByName("release")
            }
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
        buildConfig = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")
    implementation("androidx.work:work-runtime-ktx:2.9.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
}
