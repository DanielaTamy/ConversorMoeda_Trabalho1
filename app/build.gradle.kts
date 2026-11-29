import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

val awesomeApiKey = Properties().run {
    val arquivo = rootProject.file("local.properties")
    if (arquivo.isFile) arquivo.inputStream().use { load(it) }
    getProperty("awesomeApiKey", "").trim()
}
require(awesomeApiKey.all { it in '!'..'~' }) { "awesomeApiKey contém caracteres inválidos" }
val awesomeApiKeyEscaped = awesomeApiKey.replace("\\", "\\\\").replace("\"", "\\\"")

android {
    namespace = "com.example.conversormoeda"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.example.conversormoeda"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "AWESOME_API_KEY", "\"$awesomeApiKeyEscaped\"")
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.6.2")
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}
