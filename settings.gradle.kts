pluginManagement {
    repositories {
        google()
        // Espejo oficial de Google de Maven Central: evita los límites de descargas (error 429).
        maven { url = uri("https://maven-central.storage-download.googleapis.com/maven2/") }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        // Espejo oficial de Google de Maven Central: evita el error 429 (demasiadas peticiones).
        maven { url = uri("https://maven-central.storage-download.googleapis.com/maven2/") }
        mavenCentral()
    }
}
rootProject.name = "apk-guardian"
include(":app")
