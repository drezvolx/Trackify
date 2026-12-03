plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.blankpages.trackify.model"
    compileSdk = 37

    defaultConfig {
        minSdk = 26
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation("androidx.room:room-common:2.7.1")
}
