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

tasks.register<JavaExec>("liveBrowseProbe") {
  group = "verification"
  description = "Opt-in guest browse, search filter and radio check; prints counts only."
  dependsOn(tasks.testClasses)
  classpath = sourceSets.test.get().runtimeClasspath
  mainClass.set("com.hm4uc.pear.data.source.LiveBrowseProbe")
}

tasks.register<JavaExec>("liveLyricsProbe") {
  group = "verification"
  description = "Opt-in LRCLIB request; prints availability and counts, never lyric text."
  dependsOn(tasks.testClasses)
  classpath = sourceSets.test.get().runtimeClasspath
  mainClass.set("com.hm4uc.pear.data.lyrics.LiveLyricsProbe")
}

tasks.register<JavaExec>("liveRangeResumeProbe") {
  group = "verification"
  description = "Opt-in initial and resumed audio range checks without logging signed URLs."
  dependsOn(tasks.testClasses)
  classpath = sourceSets.test.get().runtimeClasspath
  mainClass.set("com.hm4uc.pear.data.source.LiveRangeResumeProbe")
}
