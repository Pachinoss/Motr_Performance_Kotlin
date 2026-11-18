import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.10"
}

val signingFile = rootProject.file("signing/germaxstudio.properties")
val signingProperties = Properties()
if (signingFile.isFile) {
    signingFile.inputStream().use { signingProperties.load(it) }
}

android {
    namespace = "com.example.taller"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.taller"
        minSdk = 26
        targetSdk = 37
        versionCode = 3
        versionName = "1.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (signingFile.isFile) {
            create("germaxstudio") {
                storeFile = rootProject.file(signingProperties.getProperty("storeFile"))
                storePassword = signingProperties.getProperty("storePassword")
                keyAlias = signingProperties.getProperty("keyAlias")
                keyPassword = signingProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            val apiUrl = providers.gradleProperty("tallerApiUrl")
                .getOrElse("http://10.0.2.2:8787/Taller_BD_cliente/")
            buildConfigField("String", "API_BASE_URL", "\"$apiUrl\"")
        }
        release {
            if (signingFile.isFile) {
                signingConfig = signingConfigs.getByName("germaxstudio")
            }
            buildConfigField("String", "API_BASE_URL", "\"https://tallermotor.loveslife.biz/\"")
            optimization {
                enable = true
            }
        }
        // APK firmado que conserva la conexión con la BD de este PC.
        create("localRelease") {
            initWith(getByName("release"))
            isDebuggable = false
            matchingFallbacks += listOf("release")
            val apiUrl = providers.gradleProperty("tallerApiUrl")
                .getOrElse("http://10.0.2.2:8787/Taller_BD_cliente/")
            buildConfigField("String", "API_BASE_URL", "\"$apiUrl\"")
        }
    }
    sourceSets {
        getByName("localRelease") {
            manifest.srcFile("src/debug/AndroidManifest.xml")
            res.directories += "src/debug/res"
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        jniLibs.useLegacyPackaging = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

tasks.register("exportLocalApk") {
    val signedApk = layout.buildDirectory.file("outputs/apk/localRelease/app-localRelease.apk")
    val exportedApk = rootProject.layout.projectDirectory.file("apptaller-local.apk")
    dependsOn("assembleLocalRelease")
    inputs.file(signedApk)
    outputs.file(exportedApk)
    doLast {
        signedApk.get().asFile.copyTo(exportedApk.asFile, overwrite = true)
    }
}

tasks.register("exportApk") {
    val signedApk = layout.buildDirectory.file("outputs/apk/release/app-release.apk")
    val exportedApk = rootProject.layout.projectDirectory.file("apptaller.apk")
    dependsOn("assembleRelease")
    inputs.file(signedApk)
    outputs.file(exportedApk)
    doLast {
        signedApk.get().asFile.copyTo(exportedApk.asFile, overwrite = true)
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.08.01"))
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.navigation:navigation-compose:2.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.3")
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("io.github.sceneview:sceneview:2.3.4")
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}

