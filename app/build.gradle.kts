// -----------------------------------------------------------------------
// BlinkBack app module.
// No INTERNET permission is ever added: nothing the app sees can leave
// the phone unless the user shares it through the Android share sheet.
// -----------------------------------------------------------------------
plugins {
   id("com.android.application")
   id("org.jetbrains.kotlin.android")
   id("org.jetbrains.kotlin.plugin.compose")
}

android {
   namespace = "com.blinkback.app"
   compileSdk = 36

   defaultConfig {
      applicationId = "com.blinkback.app"
      minSdk = 29
      targetSdk = 35
      versionCode = 1
      versionName = "0.1.0"
   }

   buildTypes {
      debug {
         isMinifyEnabled = false
      }
      release {
         isMinifyEnabled = false
         // ----- Demo builds are signed with the debug key so judges can
         // ----- sideload them; a store build would use a real key.
         signingConfig = signingConfigs.getByName("debug")
      }
   }

   compileOptions {
      sourceCompatibility = JavaVersion.VERSION_17
      targetCompatibility = JavaVersion.VERSION_17
   }

   buildFeatures {
      compose = true
      buildConfig = false
   }

   // ----- The phones we ship to are 64-bit ARM; keeps LiteRT's native
   // ----- libraries for other CPUs out of the APK.
   defaultConfig { ndk { abiFilters += "arm64-v8a" } }

   packaging {
      resources {
         excludes += setOf("/META-INF/{AL2.0,LGPL2.1}")
      }
   }

   // ----- Screenshot tests draw real screens on the JVM, no phone needed.
   testOptions {
      unitTests {
         isIncludeAndroidResources = true
         all {
            it.systemProperty("roborazzi.test.record", "true")
            it.systemProperty(
               "shots.dir",
               layout.buildDirectory.dir("shots").get().asFile.path,
            )
            it.maxHeapSize = "2g"
         }
      }
   }
}

kotlin {
   compilerOptions {
      jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
      allWarningsAsErrors.set(false)
   }
}

dependencies {
   val composeBom = platform("androidx.compose:compose-bom:2025.04.01")
   implementation(composeBom)

   implementation("androidx.core:core-ktx:1.16.0")
   implementation("androidx.activity:activity-compose:1.10.1")
   implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
   implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
   implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
   implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")

   implementation("androidx.compose.ui:ui")
   implementation("androidx.compose.ui:ui-graphics")
   implementation("androidx.compose.foundation:foundation")
   implementation("androidx.compose.animation:animation")

   // ----- On-device lens model (LiteRT, GPU when the phone has one).
   implementation("com.google.ai.edge.litert:litert:1.4.2")
   implementation("com.google.ai.edge.litert:litert-gpu:1.4.2")
   implementation("com.google.ai.edge.litert:litert-gpu-api:1.4.2")

   debugImplementation("androidx.compose.ui:ui-tooling")

   // ----- Test only: none of this reaches the APK.
   debugImplementation("androidx.compose.ui:ui-test-manifest")
   testImplementation("junit:junit:4.13.2")
   testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
   testImplementation("org.robolectric:robolectric:4.15.1")
   testImplementation("androidx.compose.ui:ui-test-junit4")
   testImplementation("io.github.takahirom.roborazzi:roborazzi:1.46.1")
   testImplementation(
      "io.github.takahirom.roborazzi:roborazzi-compose:1.46.1",
   )
}
