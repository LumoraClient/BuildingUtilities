// BuildingUtilities for Lumora: building tools for creative mode on Minecraft 26.1 and newer.
// It only uses the public Lumora API (building tools since API 1.10), no Minecraft classes and no bundled libraries.
// Install: copy addon/build/libs/lumora-building-utilities-<version>.jar into the instance folder addons/.
plugins {
    `java-library`
}

version = providers.gradleProperty("building.version").get()

base {
    archivesName.set("lumora-building-utilities")
}

dependencies {
    // provided at runtime by the Lumora client
    compileOnly(project(":lumora-api"))
    testImplementation(project(":lumora-api"))

    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}

tasks.processResources {
    val v = project.version.toString()
    inputs.property("version", v)
    filesMatching("lumora-addon.json") {
        expand("version" to v)
    }
}

tasks.jar {
    from(rootProject.file("LICENSE")) { rename { "LICENSE_lumora-building-utilities" } }
}
