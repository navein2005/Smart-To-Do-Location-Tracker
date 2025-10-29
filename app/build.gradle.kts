plugins {
    alias(libs.plugins.android.application)
    // Applying KAPT for Room
    alias(libs.plugins.kotlin.kapt)
    // === NEW PLUGIN FOR FIREBASE ===
    alias(libs.plugins.google.gms.google.services)
}

android {
    namespace = "com.example.smart_to_do_location_tracker"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.smart_to_do_location_tracker"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    // Required for Material 3 components
    buildFeatures {
        viewBinding = true
    }
}

dependencies {
    // Core Android UI/Compatibility
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)

    // --- LOCATION/ROOM/LIFECYCLE/WORKER LIBRARIES ---

    // Google Services for Maps and Location
    implementation(libs.play.services.maps)
    implementation(libs.play.services.location)

    // Room Database
    implementation(libs.room.runtime)
    // Use annotationProcessor for Java-based Room
    annotationProcessor(libs.room.compiler)

    // Lifecycle components (ViewModel and LiveData)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.livedata)

    // Legacy Support (for JobIntentService)
    implementation(libs.legacy.support.v4)

    // WorkManager (Hardcoded string to avoid TOML validation conflicts)
    implementation("androidx.work:work-runtime:2.9.0")


    // --- NEW LIBRARIES FOR AUTHENTICATION ---

    // Import the Firebase Bill of Materials (BOM)
    implementation(platform(libs.firebase.bom))

    // Firebase Authentication library (version managed by BOM)
    implementation(libs.firebase.auth)

    // Google Sign-In library (required for 'Continue with Google')
    implementation(libs.play.services.auth)


    // --- TESTING ---
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}

