plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}
android {
    namespace = "com.dayarc.journal"
    compileSdk = 36
    buildToolsVersion = "36.0.0"
    defaultConfig {
        applicationId = "com.dayarc.journal"
        minSdk = 26
        targetSdk = 36
        versionCode = 2
        versionName = "0.2.0"
    }
    buildTypes { release { isMinifyEnabled = true; isShrinkResources = true; proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro") } }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}"; excludes += "**/*.knm"; excludes += "nonJvmMain/**"; excludes += "commonMain/**"; excludes += "**/default/**"; pickFirsts += "META-INF/**" } }
}
configurations.configureEach {
    exclude(group = "androidx.datastore", module = "datastore-core-jvm")
    resolutionStrategy {
        force("androidx.collection:collection:1.4.4")
        force("androidx.collection:collection-ktx:1.4.4")
        force("androidx.collection:collection-jvm:1.4.4")
    }
}
dependencies {
    val bom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(bom)
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.13.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    testImplementation("junit:junit:4.13.2")
}

tasks.withType<JavaCompile>().configureEach {
    options.isIncremental = false
    options.isFork = false
}

// No Java sources in this project (Room/KSP generate Kotlin). AGP's javac
// worker daemon cannot connect in this sandbox (loopback TCP policy), so
// skip the empty javac task; R/BuildConfig come from AGP's generated jars.
tasks.matching { it.name == "compileDebugJavaWithJavac" || it.name == "compileReleaseJavaWithJavac" }
    .configureEach { enabled = false }
