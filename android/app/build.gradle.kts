import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// La firma vive fuera del repositorio. Sin keystore.properties, la versión release sale sin firmar.
val firma = rootProject.file("keystore.properties").takeIf { it.exists() }
    ?.let { fichero -> Properties().apply { fichero.inputStream().use(::load) } }

android {
    namespace = "com.magi.asistencia"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.magi.asistencia"
        minSdk = 27
        targetSdk = 35
        versionCode = 2
        versionName = "2.0.0"
    }

    signingConfigs {
        if (firma != null) create("release") {
            storeFile = rootProject.file(firma.getProperty("storeFile"))
            storePassword = firma.getProperty("storePassword")
            keyAlias = firma.getProperty("keyAlias")
            keyPassword = firma.getProperty("keyPassword")
        }
    }

    buildTypes {
        debug {
            // Otro servidor de pruebas: gradlew assembleDebug -Pmagi.api=http://10.0.2.2:9090
            val api = providers.gradleProperty("magi.api").getOrElse("http://10.0.2.2:8080")
            buildConfigField("String", "API", "\"$api\"")
        }
        release {
            buildConfigField("String", "API", "\"https://magi.yostesis.online\"")
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.findByName("release")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    androidResources { localeFilters += "es" }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.navigation.compose)
    implementation(libs.serialization.json)
}
