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
    maven { url = uri("https://maven.aliyun.com/repository/central") }
    maven { url = uri("https://maven.aliyun.com/repository/google") }
    maven { url = uri("https://maven.aliyun.com/repository/gradle-plugin") }
    gradlePluginPortal()
  }
}

// foojay-resolver removed: JDK 21 toolchain is provided locally (no network toolchain download).

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
  repositories {
    google()
    maven { url = uri("https://maven.aliyun.com/repository/central") }
    maven { url = uri("https://repo1.maven.org/maven2") }
    maven { url = uri("https://maven.aliyun.com/repository/google") }
  }
}

rootProject.name = "MargoBotStudio"

include(":app")
