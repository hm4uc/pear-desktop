plugins { alias(libs.plugins.android.library) }

android {
  namespace = "com.hm4uc.pear.playback"
  compileSdk = 36
  defaultConfig {
    minSdk = 26
    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
}

dependencies {
  implementation(project(":core:domain"))
  implementation(libs.media3.exoplayer)
  implementation(libs.media3.session)
  implementation(libs.coroutines.core)
  implementation(libs.serialization.json)
  implementation(libs.androidx.core)
  testImplementation(libs.junit)
  androidTestImplementation(libs.android.test.runner)
  androidTestImplementation(libs.android.test.junit)
}
