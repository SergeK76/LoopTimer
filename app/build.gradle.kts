plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "io.github.sergek76.looptimer"
    compileSdk = 34

    defaultConfig {
        applicationId = "io.github.sergek76.looptimer"
        minSdk = 26
        targetSdk = 34
        versionCode = 4
        versionName = "1.2"
    }

    signingConfigs {
        create("distribution") {
            val signingDir = file("${System.getProperty("user.home")}/.android/looptimer")
            val password = signingDir.resolve("password").takeIf { it.isFile }?.readText()?.trim()
            storeFile = signingDir.resolve("release.p12")
            storeType = "PKCS12"
            storePassword = password
            keyAlias = "looptimer"
            keyPassword = password
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("distribution")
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
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }
}

val releaseApkName = "LoopTimer_${android.defaultConfig.versionName}.apk"

tasks.register<Sync>("prepareReleaseApk") {
    dependsOn("assembleRelease")
    from(layout.buildDirectory.file("outputs/apk/release/app-release.apk"))
    into(layout.buildDirectory.dir("outputs/distribution"))
    rename { releaseApkName }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.2")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    // Плеер звука прогулки: кнопки наушников, шторка, пауза при звонке
    implementation("androidx.media3:media3-exoplayer:1.4.1")
    implementation("androidx.media3:media3-session:1.4.1")

    // Автотесты: запускаются на компьютере, в APK не попадают
    testImplementation("junit:junit:4.13.2")
}
