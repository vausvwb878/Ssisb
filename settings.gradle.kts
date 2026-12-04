pluginManagement {
  repositories {
    google()
    mavenCentral()
    gradlePluginPortal()
  }
  resolutionStrategy {
    eachPlugin {
      if (requested.id.id == "com.android.application") {
        useModule("com.android.tools.build:gradle:8.5.2")
      }
      if (requested.id.id == "org.jetbrains.kotlin.android") {
        useModule("org.jetbrains.kotlin:kotlin-gradle-plugin:2.0.21")
      }
      if (requested.id.id == "com.google.devtools.ksp") {
        useModule("com.google.devtools.ksp:com.google.devtools.ksp.gradle.plugin:2.0.21-1.0.14")
      }
      if (requested.id.id == "com.google.gms.google-services") {
        useModule("com.google.gms:google-services:4.4.2")
      }
      if (requested.id.id == "com.google.android.libraries.mapsplatform.secrets-gradle-plugin") {
        useModule("com.google.android.libraries.mapsplatform:secrets-gradle-plugin:2.0.1")
      }
    }
  }
}

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
  repositories {
    google()
    mavenCentral()
  }
}

rootProject.name = "CF Proxy Tunnel Lite"
include(":app")
