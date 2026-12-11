plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val numeroVersao = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()

android {
    namespace = "com.leadsimoveis.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.leadsimoveis.app"
        minSdk = 26
        targetSdk = 34
        versionCode = numeroVersao
        versionName = "1.$numeroVersao"
    }

    // Chave fixa: cada versão nova instala por cima da anterior, sem precisar entrar de novo.
    signingConfigs {
        create("fixo") {
            storeFile = file("leads.jks")
            storePassword = "ztK7EHX8axqG28lFHKeGeyyh"
            keyAlias = "leadsimoveis"
            keyPassword = "ztK7EHX8axqG28lFHKeGeyyh"
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("fixo")
        }
        getByName("debug") {
            signingConfig = signingConfigs.getByName("fixo")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.work:work-runtime-ktx:2.9.1")
}
