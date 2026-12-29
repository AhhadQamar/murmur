import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// ---- Release signing ------------------------------------------------------
// Secrets never live in the repo. Locally: keystore.properties (gitignored).
// In CI: MURMUR_* environment variables. See docs/SIGNING.md.
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

fun signingValue(prop: String, env: String): String? =
    (keystoreProps.getProperty(prop) ?: System.getenv(env))?.takeIf { it.isNotBlank() }

val storeFilePath = signingValue("storeFile", "MURMUR_KEYSTORE_FILE")
val storePass = signingValue("storePassword", "MURMUR_KEYSTORE_PASSWORD")
val keyAliasName = signingValue("keyAlias", "MURMUR_KEY_ALIAS")
val keyPass = signingValue("keyPassword", "MURMUR_KEY_PASSWORD")
val canSignRelease = listOf(storeFilePath, storePass, keyAliasName, keyPass).all { it != null }

android {
    namespace = "app.murmur.launcher"
    compileSdk = 36

    defaultConfig {
        applicationId = "app.murmur.launcher"
        minSdk = 23
        targetSdk = 36
        versionCode = (System.getenv("MURMUR_VERSION_CODE") ?: "1").toInt()
        // CI sets these (see docs/RELEASING.md); local builds get a dev version.
        versionName = System.getenv("MURMUR_VERSION_NAME") ?: "0.1.0-dev"
    }

    signingConfigs {
        if (canSignRelease) {
            create("release") {
                storeFile = rootProject.file(storeFilePath!!)
                storePassword = storePass
                keyAlias = keyAliasName
                keyPassword = keyPass
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (canSignRelease) signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    lint {
        abortOnError = true
        textReport = true // CI prints this when lint fails, so the actual errors are in the log
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

// Fail loudly instead of silently producing an unsigned or debug-signed release.
gradle.taskGraph.whenReady {
    val wantsRelease = allTasks.any {
        it.project == project && it.name in setOf("assembleRelease", "bundleRelease", "packageRelease")
    }
    if (wantsRelease && !canSignRelease) {
        throw GradleException(
            "Release build requested but signing is not configured. " +
                "Create keystore.properties or set MURMUR_KEYSTORE_FILE / MURMUR_KEYSTORE_PASSWORD / " +
                "MURMUR_KEY_ALIAS / MURMUR_KEY_PASSWORD. See docs/SIGNING.md.",
        )
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.animation)
    implementation(libs.androidx.annotation)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.foundation)
    implementation(libs.androidx.ui.tooling.preview)
    debugImplementation(libs.androidx.ui.tooling)

    testImplementation(libs.junit)
}
