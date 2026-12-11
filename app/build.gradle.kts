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
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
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
    buildFeatures {
        compose = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }
    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }
}

dependencies {
    val bom = platform("androidx.compose:compose-bom:2024.09.03")
    implementation(bom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.work:work-runtime-ktx:2.9.1")
}
