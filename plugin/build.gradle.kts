plugins {
    `java-library`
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
    withSourcesJar()
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

val schemaGenerator = configurations.create("schemaGenerator")

dependencies {
    api(project(":commons"))
    api("dev.matswuuu.simulator:plugin:1.0.0-SNAPSHOT") {
        exclude(group = "ru.cristalix.core", module = "custom-blocks")
    }
    api("dev.matswuuu.simulator:pet-plugin:1.0.0-SNAPSHOT")
    api("dev.matswuuu.simulator:aura-plugin:1.0.0-SNAPSHOT")

    schemaGenerator(rootProject.libs.diamondpaper)
    schemaGenerator(rootProject.libs.bukkit.api) {
        exclude(group = "ru.cristalix.core", module = "custom-blocks")
    }

    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.11.4")
    testImplementation("org.mockito:mockito-core:5.14.2")
    // diamondpaper (Bukkit API) is provided-scope transitively; tests need it at runtime (mocking player hierarchy)
    testImplementation("gg.cristalix:diamondpaper:1.4.16")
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
        relocate("com.github.ben-manes.caffeine", "$lib.com.github.ben-manes.caffeine")
    }

    compileJava {
        dependsOn("clean")
    }

    build {
        dependsOn(shadowJar)
    }

    jar {
        dependsOn(":commons:jar")
        archiveClassifier.set("thin")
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
