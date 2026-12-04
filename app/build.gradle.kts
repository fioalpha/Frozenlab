plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.baselineprofile)
}

android {
    namespace = "com.example.frozenlab"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.frozenlab"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // Assinada com a chave de debug só para instalar a release sem configurar chave.
            // Rode o lab em release: debug (JIT, sem otimizações, debugger) distorce os tempos.
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation(libs.androidx.tracing.ktx)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.profileinstaller)

    // Perfil gerado pelo módulo :benchmark (./gradlew :app:generateBaselineProfile).
    baselineProfile(project(":benchmark"))
}
