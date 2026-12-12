pluginManagement {
  repositories {
    google {
      content {
        includeGroupByRegex("com\\.android.*")
        includeGroupByRegex("com\\.google.*")
        includeGroupByRegex("androidx.*")
      }
    }
    maven { url = uri("https://repo1.maven.org/maven2") }
    maven { url = uri("https://maven.aliyun.com/repository/public") }
    gradlePluginPortal()
  }
}

plugins { id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0" }

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
  repositories {
    google()
    maven { url = uri("https://repo1.maven.org/maven2") }
    maven { url = uri("https://maven.aliyun.com/repository/public") }
  }
}

rootProject.name = "MargoBotStudio"

include(":app")
