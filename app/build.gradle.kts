plugins {
    alias(libs.plugins.android.application)
    // Activa Firebase en la app (usa google-services.json)
    id("com.google.gms.google-services")
}

android {
    namespace = "sv.ues.uessalud"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "sv.ues.uessalud"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    // Genera clases Binding para cada layout (ActivityLoginBinding, etc.)
    buildFeatures {
        viewBinding = true
    }
}

dependencies {
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")

    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)

    // ===== FIREBASE: Authentication + Firestore (base remota) =====
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")

    // ===== ROOM: base de datos local SQLite =====
    implementation("androidx.room:room-runtime:2.6.1")
    annotationProcessor("androidx.room:room-compiler:2.6.1")

    // ===== LiveData y RecyclerView (lista de citas) =====
    implementation("androidx.lifecycle:lifecycle-livedata:2.8.7")
    implementation("androidx.recyclerview:recyclerview:1.3.2")

    // ===== WORKMANAGER: sincronizar cuando vuelve internet =====
    implementation("androidx.work:work-runtime:2.9.1")

    // ===== GOOGLE MAPS =====
    implementation("com.google.android.gms:play-services-maps:19.0.0")

    // ===== SharedPreferences cifradas ("Recordarme") =====
    implementation("androidx.security:security-crypto:1.1.0-alpha06")
}

