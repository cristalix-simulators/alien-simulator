plugins {
    id("com.gradleup.shadow") version "9.2.2"
    id("dev.matswuuu.deployment")
}

ext {
    set("dockerName", "event-server")
}

deployment {
    artifact = tasks.named<com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar>("shadowJar").flatMap { it.archiveFile }
    remotePath = "event-server/plugins/app-plugin.jar"
}

java {
    targetCompatibility = JavaVersion.VERSION_25
    sourceCompatibility = JavaVersion.VERSION_25
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

dependencies {
    implementation(project(":plugin"))
    implementation(project(":event-commons"))
    implementation(rootProject.libs.simulator.event.plugin) {
        exclude(group = "ru.cristalix.core", module = "custom-blocks")
    }
    testImplementation(rootProject.libs.junit.jupiter)
    testRuntimeOnly(rootProject.libs.junit.platform.launcher)
    // diamondpaper (Bukkit API) is provided-scope transitively; tests need it at runtime, because
    // RespawnableEntityDefinition's `mob` default initialises AlienMobType, whose enum constants hold
    // constructor references to the NMS mobs. Runtime-only: no test source references NMS.
    testRuntimeOnly(rootProject.libs.diamondpaper)
}

tasks {
    named<com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar>("shadowJar") {
        archiveFileName.set("${project.name}-${project.version}.jar")
        archiveClassifier.set("")
        mergeServiceFiles()

        val lib = "${project.group}.lib"
        relocate("com.fasterxml", "$lib.com.fasterxml")
        relocate("tools.jackson", "$lib.tools.jackson")
        relocate("jakarta", "$lib.jakarta")
    }

    compileJava {
        dependsOn("clean")
    }

    // compileJava wipes build/ via clean, which can delete processResources output
    // if clean runs after it (leaving shadowJar without our own plugin.yml, so only
    // the transitive :plugin plugin.yml survives). Force resources to always be
    // (re)produced after clean.
    processResources {
        dependsOn("clean")
    }

    build {
        dependsOn(shadowJar)
    }

    jar {
        dependsOn(":plugin:jar")
        archiveClassifier.set("thin")
    }

    test {
        useJUnitPlatform()
    }
}
