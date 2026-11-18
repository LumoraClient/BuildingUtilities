dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

rootProject.name = "lumora-building-utilities"

// Public Lumora API 1.10.0 as source (from lumora-client), so the project builds without any external repository.
// At runtime the Lumora client provides the API; it is not put into the addon jar.
include(":lumora-api")
// The BuildingUtilities addon.
include(":addon")
