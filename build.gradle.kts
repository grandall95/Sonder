// Top-level build file where you can add configuration options common to all sub-projects/modules.

// Raise vulnerable transitive dependencies of Gradle plugins (AGP, Jetifier, gRPC/Netty) on the
// build classpath. Constraints only raise modules already in the graph; they add nothing new.
buildscript {
  dependencies {
    constraints {
      libs.bundles.security.constraints.get().forEach { classpath(it) }
    }
  }
}

plugins {
  alias(libs.plugins.android.application) apply false
  alias(libs.plugins.kotlin.compose) apply false
  alias(libs.plugins.google.devtools.ksp) apply false
  alias(libs.plugins.secrets) apply false
}

// Enforce the same minimum patched versions across app runtime, KSP, unit-test (Robolectric),
// and AGP internal tool configurations (e.g. UTP/lint) without ever downgrading newer versions.
val securityMinimumVersions =
  libs.bundles.security.constraints.get().associate { "${it.group}:${it.name}" to it.version!! }

fun isOlderVersion(version: String, minimum: String): Boolean {
  val partRegex = Regex("\\d+")
  val current = partRegex.findAll(version).map { it.value.toInt() }.toList()
  val min = partRegex.findAll(minimum).map { it.value.toInt() }.toList()
  for (i in 0 until maxOf(current.size, min.size)) {
    val diff = current.getOrElse(i) { 0 } - min.getOrElse(i) { 0 }
    if (diff != 0) return diff < 0
  }
  return false
}

allprojects {
  configurations.configureEach {
    resolutionStrategy.eachDependency {
      val minimum =
        securityMinimumVersions["${requested.group}:${requested.name}"] ?: return@eachDependency
      val version =
        requested.version?.takeUnless { it.isEmpty() || it.any { c -> c in "[]()+," } }
          ?: return@eachDependency
      // Never swap Guava flavor (-android vs -jre).
      if (requested.group == "com.google.guava" &&
        requested.name == "guava" &&
        !version.endsWith("-jre")
      ) {
        return@eachDependency
      }
      // Only raise Netty 4.1.x artifacts to the patched 4.1.x release.
      if (requested.group == "io.netty" && !version.startsWith("4.1.")) {
        return@eachDependency
      }
      if (isOlderVersion(version, minimum)) {
        useVersion(minimum)
        because("Minimum patched version for known security vulnerabilities")
      }
    }
  }
}
