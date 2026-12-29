import com.github.jk1.license.render.InventoryHtmlReportRenderer
import com.github.jk1.license.render.JsonReportRenderer
import com.github.jk1.license.render.ReportRenderer
import java.util.Properties

plugins {
    id("com.github.jk1.dependency-license-report")
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

val appVersionProperties = Properties().apply {
    rootProject.file("version.properties").inputStream().use { load(it) }
}
val appVersionName = appVersionProperties.getProperty("VERSION_NAME")?.trim()
    ?: error("VERSION_NAME is missing from version.properties")
val appVersionCode = appVersionProperties.getProperty("VERSION_CODE")?.trim()?.toIntOrNull()
    ?: error("VERSION_CODE must be a positive integer in version.properties")

if (!Regex("""^\d+\.\d+\.\d+$""").matches(appVersionName)) {
    error("VERSION_NAME must use MAJOR.MINOR.PATCH format, for example 1.0.0")
}
if (appVersionCode <= 0) {
    error("VERSION_CODE must be greater than zero")
}

val releaseKeystorePath = System.getenv("ANDROID_KEYSTORE_PATH")
val releaseStorePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
val releaseKeyAlias = System.getenv("ANDROID_KEY_ALIAS")
val releaseKeyPassword = System.getenv("ANDROID_KEY_PASSWORD")
val hasReleaseSigning = listOf(
    releaseKeystorePath,
    releaseStorePassword,
    releaseKeyAlias,
    releaseKeyPassword
).all { !it.isNullOrBlank() }

val stagingMarketEndpoint = "https://phone-xray-ai-staging.sepehr2sodoury.workers.dev/v1/device-value/market"
val productionMarketEndpoint = providers.gradleProperty("PHONE_XRAY_MARKET_ENDPOINT")
    .orElse(providers.environmentVariable("PHONE_XRAY_MARKET_ENDPOINT"))
    .getOrElse("https://phone-xray-ai.sepehr2sodoury.workers.dev/v1/device-value/market")
android {
    namespace = "com.sepehrirl.phonexray"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.sepehrirl.phonexray"
        minSdk = 26
        targetSdk = 35
        versionCode = appVersionCode
        versionName = appVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(releaseKeystorePath!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            buildConfigField("String", "MARKET_API_ENDPOINT", "\"$stagingMarketEndpoint\"")
            buildConfigField("String", "DEVICE_VALUE_ANALYSIS_ENDPOINT", "\"https://phone-xray-ai-staging.sepehr2sodoury.workers.dev/v1/device-value/analyze\"")
            buildConfigField("String", "DEVICE_VALUE_STATUS_ENDPOINT", "\"https://phone-xray-ai-staging.sepehr2sodoury.workers.dev/v1/device-value/status\"")
        }
        release {
            buildConfigField("String", "MARKET_API_ENDPOINT", "\"$productionMarketEndpoint\"")
            buildConfigField("String", "DEVICE_VALUE_ANALYSIS_ENDPOINT", "\"https://phone-xray-ai.sepehr2sodoury.workers.dev/v1/device-value/analyze\"")
            buildConfigField("String", "DEVICE_VALUE_STATUS_ENDPOINT", "\"https://phone-xray-ai.sepehr2sodoury.workers.dev/v1/device-value/status\"")
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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
        buildConfig = true
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.02.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.navigation:navigation-compose:2.8.8")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("dev.chrisbanes.haze:haze:1.5.4")
    implementation("dev.chrisbanes.haze:haze-materials:1.5.4")
    implementation("androidx.datastore:datastore-preferences:1.1.3")
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.1")

    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.1")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.room:room-testing:2.6.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

licenseReport {
    projects = arrayOf(project)
    buildScriptProjects = arrayOf(rootProject, project)
    configurations = arrayOf("releaseRuntimeClasspath")
    unionParentPomLicenses = true
    outputDir = layout.buildDirectory.dir("reports/dependency-license").get().asFile.absolutePath
    renderers = arrayOf<ReportRenderer>(
        JsonReportRenderer("android-dependencies.json", true),
        InventoryHtmlReportRenderer("index.html", "PhoneXray Android dependencies")
    )
}
