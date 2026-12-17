plugins {
  alias(libs.plugins.android.library)
  alias(libs.plugins.ksp)
}

android {
  namespace = "com.hm4uc.pear.storage"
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

ksp { arg("room.schemaLocation", "$projectDir/schemas") }

dependencies {
  implementation(project(":core:domain"))
  implementation(libs.room.runtime)
  implementation(libs.datastore.preferences)
  implementation(libs.coroutines.core)
  ksp(libs.room.compiler)
  androidTestImplementation(libs.android.test.runner)
  androidTestImplementation(libs.android.test.junit)
  androidTestImplementation(libs.coroutines.test)
}
