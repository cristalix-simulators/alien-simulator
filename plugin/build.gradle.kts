plugins {
    id("com.gradleup.shadow") version "9.2.2"
}

ext {
    set("sourcePath", "${name}-${version}.jar")
    set("outputPath", "game-server/plugins/Simulator-plugin.jar")
    set("dockerName", "game-server")
}

java {
    targetCompatibility = JavaVersion.VERSION_25
    sourceCompatibility = JavaVersion.VERSION_25
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

dependencies {
    implementation(project(":commons"))
    implementation("dev.matswuuu.simulator:plugin:1.0.0-SNAPSHOT") {
        exclude(group = "ru.cristalix.core", module = "custom-blocks")
    }
    implementation("dev.matswuuu.simulator:pet-plugin:1.0.0-SNAPSHOT")
    implementation("dev.matswuuu.simulator:aura-plugin:1.0.0-SNAPSHOT")
}

tasks {
    named<com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar>("shadowJar") {
        archiveFileName.set(ext.get("sourcePath") as String)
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

    build {
        dependsOn(shadowJar)
    }

    jar {
        dependsOn(":commons:jar")
    }
}
