import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

val runNumber = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1

// versionCode precisa SEMPRE crescer, senão o Android recusa a atualização.
// O workflow define VERSION_CODE (minutos desde 1970, hoje ~29 milhões), maior que qualquer
// número de execução antigo. Fora do GitHub, usa o relógio local pelo mesmo critério.
val appVersionCode: Int = System.getenv("VERSION_CODE")?.toIntOrNull()
    ?: (System.currentTimeMillis() / 60000L).toInt()

// Data/hora da compilação (horário de Brasília): vira a "última revisão" mostrada no app.
val buildDate: String = ZonedDateTime
    .now(ZoneId.of("America/Sao_Paulo"))
    .format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))

// Dados exibidos em Configurações > Sobre. Edite aqui se precisar mudar.
val ownerName = "Willian R Rocha"
val ownerContact = "willian.wrr1@gmail.com"

android {
    namespace = "br.com.noticiastech"
    compileSdk = 34

    defaultConfig {
        applicationId = "br.com.noticiastech"
        minSdk = 33
        targetSdk = 34
        versionCode = appVersionCode
        versionName = "1.1.$runNumber"

        buildConfigField("String", "OWNER_NAME", "\"$ownerName\"")
        buildConfigField("String", "OWNER_CONTACT", "\"$ownerContact\"")
        buildConfigField("String", "BUILD_DATE", "\"$buildDate\"")
    }

    // Chave fixa (a "debug key" padrão do Android, sem segredo) guardada no repositório.
    // Assim todo APK gerado pelo GitHub Actions tem a mesma assinatura e um novo APK
    // atualiza o app já instalado, sem precisar desinstalar.
    signingConfigs {
        create("shared") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("shared")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("shared")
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
        buildConfig = true
        compose = true
    }
    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")

    implementation(platform("androidx.compose:compose-bom:2024.09.03"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")

    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    implementation("androidx.work:work-runtime-ktx:2.9.1")
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jsoup:jsoup:1.17.2")
    implementation("io.coil-kt:coil-compose:2.7.0")
}
