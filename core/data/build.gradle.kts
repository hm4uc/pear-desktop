plugins { alias(libs.plugins.kotlin.jvm) }

java {
  sourceCompatibility = JavaVersion.VERSION_17
  targetCompatibility = JavaVersion.VERSION_17
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
  implementation(project(":core:domain"))
  implementation(libs.okhttp)
  implementation(libs.serialization.json)
  implementation(libs.coroutines.core)
  implementation(libs.newpipe.extractor)
  testImplementation(libs.junit)
  testImplementation(libs.mockwebserver)
  testImplementation(libs.coroutines.test)
}

tasks.register<JavaExec>("liveSourceProbe") {
  group = "verification"
  description = "Opt-in live YouTube Music metadata, pagination and audio range check."
  dependsOn(tasks.testClasses)
  classpath = sourceSets.test.get().runtimeClasspath
  mainClass.set("com.hm4uc.pear.data.source.LiveSourceProbe")
}
