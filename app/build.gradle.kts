plugins {
 id("com.android.application")
 id("org.jetbrains.kotlin.android")
 id("org.jetbrains.kotlin.plugin.compose")
}
android {
 namespace = "com.armdrive.ai"
 compileSdk = 35
 defaultConfig { applicationId = "com.armdrive.ai"; minSdk = 24; targetSdk = 35; versionCode = 1; versionName = "0.1.0" }
 buildFeatures { compose = true; buildConfig = true }
 flavorDimensions += "design"
 productFlavors {
  create("classic") {
   dimension = "design"
   applicationIdSuffix = ".classic"
   versionNameSuffix = "-classic"
   resValue("string", "app_name", "ARM DRIVE AI — Classic Sport")
  }
  create("racing") {
   dimension = "design"
   applicationIdSuffix = ".racing"
   versionNameSuffix = "-racing"
   resValue("string", "app_name", "ARM DRIVE AI — Racing")
  }
 }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget = "17" }
}
dependencies {
 implementation(platform("androidx.compose:compose-bom:2024.12.01"))
 implementation("androidx.activity:activity-compose:1.10.0")
 implementation("androidx.core:core-ktx:1.15.0")
 implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
 implementation("androidx.camera:camera-core:1.4.1")
 implementation("androidx.camera:camera-camera2:1.4.1")
 implementation("androidx.camera:camera-lifecycle:1.4.1")
 implementation("androidx.camera:camera-view:1.4.1")
 implementation("com.google.mlkit:image-labeling:17.0.9")
 implementation("com.google.android.gms:play-services-ads:23.6.0")
 implementation("com.google.guava:guava:33.3.1-android")
 implementation("io.coil-kt:coil-compose:2.7.0")
 implementation("androidx.compose.ui:ui")
 implementation("androidx.compose.ui:ui-graphics")
 implementation("androidx.compose.ui:ui-tooling-preview")
 implementation("androidx.compose.material3:material3")
 debugImplementation("androidx.compose.ui:ui-tooling")
}
