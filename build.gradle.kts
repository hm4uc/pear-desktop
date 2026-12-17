import org.gradle.api.artifacts.ProjectDependency

plugins {
  alias(libs.plugins.android.application) apply false
  alias(libs.plugins.android.library) apply false
  alias(libs.plugins.kotlin.jvm) apply false
  alias(libs.plugins.kotlin.compose) apply false
  alias(libs.plugins.ksp) apply false
}

val verifyArchitecture by tasks.registering {
  group = "verification"
  description = "Checks module dependencies and keeps domain/presentation independent of adapters."
  doLast {
    val allowed = mapOf(
      ":core" to emptySet(),
      ":app" to setOf(":core:domain", ":core:data", ":core:playback", ":core:storage"),
      ":core:domain" to emptySet(),
      ":core:data" to setOf(":core:domain"),
      ":core:playback" to setOf(":core:domain"),
      ":core:storage" to setOf(":core:domain"),
    )
    subprojects.forEach { module ->
      check(module.path in allowed) { "Declare the architecture policy for ${module.path}." }
      val dependencies = module.configurations.flatMap { configuration ->
        configuration.dependencies.withType(ProjectDependency::class.java).map { it.path }
      }.filter { it != module.path }.toSet()
      check(dependencies.all { it in allowed.getValue(module.path) }) {
        "Forbidden project dependency from ${module.path}: ${dependencies - allowed.getValue(module.path)}"
      }
    }
    val domain = project(":core:domain")
    check(!domain.plugins.hasPlugin("com.android.library")) { "Domain must remain Kotlin/JVM." }
    val forbiddenDomain = Regex("""^import\s+(android\.|androidx\.|com\.hm4uc\.pear\.(data|storage|playback|app)\.)""")
    fileTree("core/domain/src").matching { include("**/*.kt") }.forEach { source ->
      check(source.readLines().none { forbiddenDomain.containsMatchIn(it) }) {
        "Framework or adapter import in domain: ${source.relativeTo(rootDir)}"
      }
    }
    val forbiddenUi = Regex("""^import\s+(com\.hm4uc\.pear\.(data|storage|playback)\.|androidx\.media3\.)""")
    fileTree("app/src/main/kotlin/com/hm4uc/pear/app/feature").matching { include("**/*.kt") }.forEach { source ->
      check(source.readLines().none { forbiddenUi.containsMatchIn(it) }) {
        "Presentation must use domain contracts: ${source.relativeTo(rootDir)}"
      }
    }
    logger.lifecycle("Architecture verified: app -> adapters/domain; adapters -> domain; domain -> Kotlin/JVM.")
  }
}

subprojects {
  tasks.matching { it.name == "check" || it.name == "preBuild" }.configureEach {
    dependsOn(verifyArchitecture)
  }
}
