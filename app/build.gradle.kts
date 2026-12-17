plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
}

android {
  namespace = "com.hm4uc.pear.app"
  compileSdk = 36

  defaultConfig {
    applicationId = "com.hm4uc.pear"
    minSdk = 26
    targetSdk = 36
    versionCode = 1
    versionName = "0.1.0"
    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  buildTypes {
    debug {
      applicationIdSuffix = ".debug"
      versionNameSuffix = "-debug"
    }
    release {
      isMinifyEnabled = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
    create("qa") {
      initWith(getByName("release"))
      applicationIdSuffix = ".qa"
      versionNameSuffix = "-qa"
      signingConfig = signingConfigs.getByName("debug")
      matchingFallbacks += listOf("release")
    }
  }

  compileOptions {
    isCoreLibraryDesugaringEnabled = true
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  buildFeatures { compose = true }
}

dependencies {
  coreLibraryDesugaring(libs.desugar)
  implementation(project(":core:domain"))
  implementation(project(":core:data"))
  implementation(project(":core:playback"))
  implementation(project(":core:storage"))
  implementation(platform(libs.compose.bom))
  implementation(libs.compose.ui)
  implementation(libs.compose.foundation)
  implementation(libs.compose.material3)
  implementation(libs.activity.compose)
  implementation(libs.appcompat)
  implementation(libs.lifecycle.viewmodel.compose)
  implementation(libs.lifecycle.runtime.compose)
  implementation(libs.coroutines.core)
  implementation(libs.compose.icons)
  implementation(libs.coil.compose)
  implementation(libs.coil.network)
  testImplementation(libs.junit)
  testImplementation(libs.coroutines.test)
  androidTestImplementation(libs.android.test.runner)
  androidTestImplementation(libs.android.test.junit)
  androidTestImplementation(libs.coroutines.test)
  androidTestImplementation(platform(libs.compose.bom))
  androidTestImplementation(libs.compose.ui.test)
  debugImplementation(libs.compose.ui.test.manifest)
}
