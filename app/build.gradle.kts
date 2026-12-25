import java.time.LocalDate
import java.time.ZoneId

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Versão única do app; o site (updates.json) e o aviso de atualização usam este valor.
// Release solicitada pelo mantenedor. versionCode > v0.1.0 para atualização sem perda de dados.
val appVersionName = "1.8.1"
val appVersionCode = 30
// Dia em que esta versão foi gerada (horário de Brasília), mostrado ao lado da versão no app.
val appBuildDate: String = LocalDate.now(ZoneId.of("America/Sao_Paulo")).toString()

// Canal Google Play: `./gradlew bundleRelease -Pplay=true`. A Play proíbe que o app se atualize fora da loja,
// então nesse build o aviso de nova versão do site (#39) fica desligado. Sem a propriedade = APK do site.
// #110: o mesmo build esconde a tela "Apoie o projeto" (política de pagamentos do Play; decisão pendente do mantenedor).
val playBuild = providers.gradleProperty("play").orNull == "true"
// R8 (encolher e otimizar) no build da Play desde a 1.6. `-Pr8smoke=true` assina o mesmo build com a chave de
// debug para o teste de fumaça no emulador do CI (o APK do site continua sem R8).
val r8Smoke = providers.gradleProperty("r8smoke").orNull == "true"

android {
    namespace = "com.pt2vhf.aprs"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.pt2vhf.aprs"
        minSdk = 26
        targetSdk = 36  // exigência da Google Play desde 31/08/2026
        versionCode = appVersionCode
        versionName = appVersionName
        buildConfigField("String", "BUILD_DATE", "\"$appBuildDate\"")
        buildConfigField("boolean", "SELF_UPDATE", (!playBuild).toString())
        buildConfigField("boolean", "SUPPORT_SCREEN", (!playBuild).toString())
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Assinatura vinda dos segredos do GitHub Actions (nunca do repositório).
    val keystorePath = System.getenv("ANDROID_KEYSTORE_FILE")
    signingConfigs {
        if (keystorePath != null) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("ANDROID_KEY_ALIAS")
                keyPassword = System.getenv("ANDROID_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = playBuild
            isShrinkResources = playBuild
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (r8Smoke) signingConfig = signingConfigs.getByName("debug")
            else if (keystorePath != null) signingConfig = signingConfigs.getByName("release")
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
    testOptions { unitTests.isReturnDefaultValues = true }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("org.osmdroid:osmdroid-android:6.1.20")
    // #110 PT2VHF Support: verificação Ed25519 (Android só tem Ed25519 nativo na API 33+; minSdk é 26) e QR Code local.
    // Tink: Google, Apache-2.0. ZXing core: Apache-2.0, Java puro, sem acesso à rede.
    implementation("com.google.crypto.tink:tink-android:1.24.0")
    implementation("com.google.zxing:core:3.5.4")
    // 1.6: aviso de versão nova da Google Play ao abrir o app (In-App Updates, fluxo flexível). Só é usado no
    // build da Play; o APK do site continua com o aviso próprio (#39).
    implementation("com.google.android.play:app-update:2.1.0")
    implementation("com.google.android.play:app-update-ktx:2.1.0")
    // app-update-ktx traz fragment 1.1 por transitividade; o lint (InvalidFragmentVersionForActivityResult) exige >= 1.3.
    implementation("androidx.fragment:fragment-ktx:1.8.5")
    testImplementation("junit:junit:4.13.2")
    // #58.1: org.json real nos testes de unidade (o android.jar só tem stubs).
    testImplementation("org.json:json:20240303")
    // #110: teste de interface da tela de apoio em emulador (CI), só no androidTest.
    androidTestImplementation(composeBom)
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
}
