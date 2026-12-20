import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Cloudflare のサーバーの場所とアプリの鍵。空なら、データはこの端末の中だけで動く（サーバーなし）。
// 値は環境変数か ~/.gradle/gradle.properties の my100.apiBase / my100.appKey から入れる（リポジトリには書かない）
fun setting(name: String, env: String): String =
    (System.getenv(env) ?: (project.findProperty(name) as String?) ?: "").trim()

android {
    namespace = "works.mawaru.nihongo"
    compileSdk = 36

    defaultConfig {
        applicationId = "works.mawaru.nihongo"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        buildConfigField("String", "API_BASE", "\"${setting("my100.apiBase", "MY100_API_BASE")}\"")
        buildConfigField("String", "APP_KEY", "\"${setting("my100.appKey", "MY100_APP_KEY")}\"")
    }

    // 試作用の固定デバッグ署名。ビルドのたびに鍵が変わると上書き更新できないので、鍵をリポジトリに置く（公開用ではない）
    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            isMinifyEnabled = false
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
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(project(":mawaru-ui"))
    val composeBom = platform("androidx.compose:compose-bom:2025.10.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3:1.4.0")
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.navigation:navigation-compose:2.9.5")
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
}
