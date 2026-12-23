import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Número da versão: VERSION_CODE e VERSION_NAME vêm dos workflows; no computador fica 1 e 0.1.0.
val codigoBase = (System.getenv("VERSION_CODE") ?: "1").toInt()
val nomeVersao = System.getenv("VERSION_NAME") ?: "0.1.0"

// A chave de envio da Play Store só existe nos workflows (secrets). Nunca fica no repositório.
val chave: String? = System.getenv("ANDROID_KEYSTORE_PATH")

android {
    namespace = "com.rayandiniz.launcher"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.rayandiniz.launcher"
        minSdk = 21
        targetSdk = 35
        versionName = nomeVersao
    }

    // Um código só, dois apps: celular e TV (smart TV e TV box).
    // Os dois usam o mesmo pacote, para ficarem na mesma página da Play Store;
    // o número da versão é diferente (final 0 no celular, final 1 na TV), como a loja pede.
    flavorDimensions += "tela"
    productFlavors {
        create("celular") {
            dimension = "tela"
            versionCode = codigoBase * 10
            buildConfigField("boolean", "TV", "false")
        }
        create("tv") {
            dimension = "tela"
            versionCode = codigoBase * 10 + 1
            buildConfigField("boolean", "TV", "true")
        }
    }

    signingConfigs {
        if (chave != null) {
            create("loja") {
                storeFile = file(chave)
                storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("ANDROID_KEY_ALIAS")
                keyPassword = System.getenv("ANDROID_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (chave != null) {
                signingConfig = signingConfigs.getByName("loja")
            }
        }
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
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
    // Sem bibliotecas no app: só o Android e o Kotlin, para a tela inicial abrir rápido e ocupar pouco.
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
