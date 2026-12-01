plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.gms.google-services")
}

val copyEntryScreenResource = tasks.register<Copy>("copyEntryScreenResource") {
    from(rootProject.file("شاشة دخول 2.jpg"))
    into(layout.buildDirectory.dir("generated/entryScreenRes/drawable-nodpi"))
    rename { "entry_screen.jpg" }
}

android {
    sourceSets.getByName("main").res.srcDir(layout.buildDirectory.dir("generated/entryScreenRes"))
    namespace = "com.alaseel.communications"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.alaseel.communications"
        minSdk = 23
        targetSdk = 35
        versionCode = providers.gradleProperty("appVersionCode").orElse("2").get().toInt()
        versionName = providers.gradleProperty("appVersionName").orElse("0.2.0").get()
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

tasks.named("preBuild").configure {
    dependsOn(copyEntryScreenResource)
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3:1.3.1")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("io.coil-kt:coil-compose:2.7.0")
    // Pin FCM to 25.x to retain support for Android 6.0 (minSdk 23).
    implementation("com.google.firebase:firebase-messaging:25.1.3")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
