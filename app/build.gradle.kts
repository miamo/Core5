plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.navigation.safeargs)
    alias(libs.plugins.kotlin.compose)
}

// Resolve TensorFlow namespace conflicts
configurations.all {
    resolutionStrategy {
        force(libs.tensorflow.lite)
        force(libs.tensorflow.lite.support)
    }
}

android {
    namespace = "com.miamo.core5"
    compileSdk = 36
    
    defaultConfig {
        applicationId = "com.miamo.core5"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.4.4"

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
        debug {
            // Add debug-specific configurations for memory management
            isDebuggable = true
        }
    }
    
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    
    kotlinOptions {
        jvmTarget = "11"
    }
    
    // KSP configuration for better build performance
    ksp {
        arg("room.schemaLocation", "$projectDir/schemas")
        arg("room.incremental", "true")
        arg("room.expandProjection", "true")
    }
    
    buildFeatures {
        viewBinding = true
        compose = true
    }

    lint {
        baseline = file("lint-baseline.xml")
        abortOnError = false
    }
    
    // Add packaging options to help with memory management and resolve TensorFlow namespace conflicts
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            pickFirsts += "META-INF/gradle/incremental.annotation.processors"
            
            // Resolve TensorFlow Lite namespace conflicts
            pickFirsts += "META-INF/services/org.tensorflow.lite.InterpreterFactory"
            pickFirsts += "META-INF/services/org.tensorflow.lite.TensorFlowLite"
            pickFirsts += "META-INF/services/org.tensorflow.lite.support.common.TensorImage"
            
            // Exclude conflicting API modules
            excludes += "META-INF/services/org.tensorflow.lite.InterpreterFactoryApi"
            excludes += "META-INF/services/org.tensorflow.lite.support.common.TensorImageApi"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.livedata.ktx)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    
    // Navigation Component
    implementation(libs.androidx.navigation.fragment.ktx)
    implementation(libs.androidx.navigation.ui.ktx)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.fragment.ktx)
    
    // Material Design - Ensure proper version compatibility
    implementation(libs.material)
    
    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    ksp(libs.androidx.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.fragment)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.hilt.work)
    
    // Glide - Updated to latest stable version to resolve ashmem warnings
    implementation(libs.glide)
    ksp(libs.glide.compiler)
    
    // Add Glide memory management modules
    implementation(libs.glide.annotations)
    implementation(libs.glide.okhttp3.integration)
    
    // TensorFlow Lite for machine learning exercise detection
    implementation(libs.tensorflow.lite)
    implementation(libs.tensorflow.lite.api)
    implementation(libs.tensorflow.lite.metadata)
    
    // Add memory management libraries
    implementation(libs.androidx.collection.ktx)
    
    // Speech recognition is built into Android framework - no additional dependency needed
    
    // Gson for JSON conversion
    implementation(libs.gson)
    
    // Google Play Services base for availability checking
    implementation(libs.play.services.base)
    
    // WorkManager for background tasks
    implementation(libs.androidx.work.runtime.ktx)
    
    // Health Connect
    implementation(libs.androidx.health.connect)
    
    // Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material.icons.extended)
    
    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}