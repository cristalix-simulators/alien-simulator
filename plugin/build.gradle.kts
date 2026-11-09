plugins {
    `java-library`
    id("com.gradleup.shadow") version "9.2.2"
    id("dev.matswuuu.deployment")
}

ext {
    set("dockerName", "game-server")
}

deployment {
    artifact = tasks.named<com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar>("shadowJar").flatMap { it.archiveFile }
    remotePath = "game-server/plugins/app-plugin.jar"
}

java {
    targetCompatibility = JavaVersion.VERSION_25
    sourceCompatibility = JavaVersion.VERSION_25
    withSourcesJar()
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

val schemaGenerator = configurations.create("schemaGenerator")

dependencies {
    api(project(":commons"))
    api(rootProject.libs.simulator.plugin) {
        exclude(group = "ru.cristalix.core", module = "custom-blocks")
    }

    schemaGenerator(rootProject.libs.diamondpaper)
    schemaGenerator(rootProject.libs.bukkit.api) {
        exclude(group = "ru.cristalix.core", module = "custom-blocks")
    }

    testImplementation(rootProject.libs.junit.jupiter)
    testRuntimeOnly(rootProject.libs.junit.platform.launcher)
    testImplementation(rootProject.libs.mockito.core)
    // diamondpaper (Bukkit API) is provided-scope transitively; tests need it at runtime (mocking player hierarchy)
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
        relocate("com.github.ben-manes.caffeine", "$lib.com.github.ben-manes.caffeine")
    }

    compileJava {
        dependsOn("clean")
    }

    // compileJava wipes build/ via clean, which can delete processResources output
    // if clean runs after it (leaving shadowJar without plugin.yml). Force resources
    // to always be (re)produced after clean.
    processResources {
        dependsOn("clean")
    }

    build {
        dependsOn(shadowJar)
    }

    jar {
        dependsOn(":commons:jar")
        archiveClassifier.set("thin")
        // This plain jar is only an intermediate consumed by :event-plugin's shadowJar
        // (never deployed: *-thin.jar is stripped from Docker images and CI artifacts).
        // It must not carry plugin.yml, otherwise :event-plugin:shadowJar ends up with
        // two plugin.yml files (this one and event-plugin's own) and the winner is
        // order-dependent. :plugin's deployable shadowJar is unaffected: it picks up
        // its own plugin.yml from sourceSets.main.output directly.
        exclude("plugin.yml")
    }

    test {
        useJUnitPlatform()
        systemProperty("net.bytebuddy.experimental", "true")
    }

    register<JavaExec>("generateSchemas") {
        group = "build"
        description = "Generate configuration JSON schemas"
        classpath = sourceSets["main"].runtimeClasspath + schemaGenerator
        mainClass.set("dev.matswuuu.simulator.alien.config.AlienSchemaGenerator")
    }
}
