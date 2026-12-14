import java.util.Properties

/** Lee la configuración pública de Firebase (no es secreta: la protegen las reglas de Firestore). */
@Suppress("UNCHECKED_CAST")
fun firebaseConfig(file: File, packageName: String): Map<String, String> {
    val env = mapOf(
        "apiKey" to System.getenv("FIREBASE_API_KEY"),
        "appId" to System.getenv("FIREBASE_APP_ID"),
        "projectId" to System.getenv("FIREBASE_PROJECT_ID"),
    )
    if (env.values.all { !it.isNullOrBlank() }) return env as Map<String, String>
    if (!file.exists()) return emptyMap()
    val json = groovy.json.JsonSlurper().parse(file) as Map<String, Any?>
    val project = json["project_info"] as Map<String, Any?>
    val clients = json["client"] as List<Map<String, Any?>>
    val client = clients.firstOrNull {
        ((it["client_info"] as Map<String, Any?>)["android_client_info"] as Map<String, Any?>)["package_name"] == packageName
    } ?: clients.first()
    val apiKey = (client["api_key"] as List<Map<String, Any?>>).first()["current_key"] as String
    return mapOf(
        "apiKey" to apiKey,
        "appId" to (client["client_info"] as Map<String, Any?>)["mobilesdk_app_id"] as String,
        "projectId" to project["project_id"] as String,
    )
}

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "com.fitrank.app"
    compileSdk = 36

    defaultConfig {
        // Identificador único en Play Store: no se puede cambiar después de publicar.
        applicationId = "io.github.prizuuuuu.fitrank"
        minSdk = 26
        targetSdk = 36
        // Play exige un número mayor en cada subida: GitHub Actions usa el número de ejecución.
        versionCode = (System.getenv("VERSION_CODE") ?: "1").toInt()
        versionName = System.getenv("VERSION_NAME") ?: "1.0.0"

        // Ranking con amigos: configuración de Firebase sacada de firebase/google-services.json
        // (se descarga de la consola de Firebase) o de variables de entorno. Sin ella, el ranking queda desactivado.
        val firebase = firebaseConfig(rootProject.file("firebase/google-services.json"), "io.github.prizuuuuu.fitrank")
        buildConfigField("String", "FIREBASE_API_KEY", "\"${firebase["apiKey"].orEmpty()}\"")
        buildConfigField("String", "FIREBASE_APP_ID", "\"${firebase["appId"].orEmpty()}\"")
        buildConfigField("String", "FIREBASE_PROJECT_ID", "\"${firebase["projectId"].orEmpty()}\"")
    }

    // Firma de subida a Play Store: keystore.properties (local, fuera de git) o variables de entorno (GitHub Actions).
    val keystore = Properties().apply {
        rootProject.file("keystore.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
    }
    fun secret(key: String, env: String): String? = keystore.getProperty(key) ?: System.getenv(env)?.takeIf { it.isNotBlank() }
    val storePath = secret("storeFile", "FITRANK_KEYSTORE")

    signingConfigs {
        if (storePath != null) {
            create("upload") {
                storeFile = rootProject.file(storePath)
                storePassword = secret("storePassword", "FITRANK_KEYSTORE_PASSWORD")
                keyAlias = secret("keyAlias", "FITRANK_KEY_ALIAS")
                keyPassword = secret("keyPassword", "FITRANK_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("upload")
        }
        debug {
            // La versión de pruebas convive con la de Play Store en el mismo teléfono.
            applicationIdSuffix = ".debug"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true; buildConfig = true }
    testOptions { unitTests.isIncludeAndroidResources = true }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("androidx.glance:glance-appwidget:1.1.1")
    implementation("androidx.health.connect:connect-client:1.1.0")
    // Ranking con amigos (Firebase: inicio de sesión anónimo + Firestore).
    implementation(platform("com.google.firebase:firebase-bom:35.3.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.9.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("androidx.glance:glance-appwidget-testing:1.1.1")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

tasks.withType<Test>().configureEach {
    systemProperty("robolectric.dependency.repo.url", "https://repo1.maven.org/maven2")
    maxHeapSize = "2g"
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}
