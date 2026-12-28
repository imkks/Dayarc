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
        versionCode = 10
        versionName = "0.3.3"
    }
    // Stable debug signing: if dayarc-debug.keystore sits at the repo root, every
    // local build shares one identity so updates install over previous builds.
    // (Each fresh debug keystore previously made every APK uninstallable over
    // the last, which kept the crashing build on the phone.) CI/fresh clones
    // without the file keep the default debug signing.
    signingConfigs {
        val stable = rootProject.file("dayarc-debug.keystore")
        if (stable.exists()) create("stableDebug") {
            storeFile = stable; storePassword = "android"
            keyAlias = "dayarc-debug"; keyPassword = "android"
        }
    }
    buildTypes {
        debug {
            if (rootProject.file("dayarc-debug.keystore").exists()) {
                signingConfig = signingConfigs.getByName("stableDebug")
            }
        }
        release { isMinifyEnabled = true; isShrinkResources = true; proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro") }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}"; excludes += "**/*.knm"; excludes += "nonJvmMain/**"; excludes += "commonMain/**"; excludes += "**/default/**"; pickFirsts += "META-INF/**" } }
}
// Room generates DayarcDb_Impl / EntryDao_Impl / FavouriteDao_Impl.
// Generate them as Kotlin so they are compiled by kotlinc. Never disable
// the javac tasks to work around sandbox limits: that shipped APKs without
// those classes and the app crashed on launch opening the database.
ksp {
    arg("room.generateKotlin", "true")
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

