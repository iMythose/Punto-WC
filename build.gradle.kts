// build.gradle.kts (raíz)
plugins {
    id("com.android.application") version "8.13.0" apply false
    id("com.android.library") version "8.13.0" apply false
    kotlin("android") version "1.9.0" apply false
    kotlin("kapt") version "1.9.0" apply false
}

buildscript {
    dependencies {
        classpath("com.google.gms:google-services:4.4.0") // Plugin Firebase
    }
}

