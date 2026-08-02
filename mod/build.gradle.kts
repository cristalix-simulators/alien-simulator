plugins {
    alias(libs.plugins.cristalix.bundler)
}

ext {
    set("sourcePath", "${name}-bundle-${version}.jar")
    set("outputPath", "game-server/mods/Simulator-mod.jar")
}

java {
    targetCompatibility = JavaVersion.VERSION_1_8
    sourceCompatibility = JavaVersion.VERSION_1_8
    toolchain {
        languageVersion = JavaLanguageVersion.of(8)
    }
}

bundle {
    modName = "AlienSimulator"
    mainClass = "dev.matswuuu.simulator.alien.AlienSimulatorMod"
    author = "matswuuu"
    asyncModLoad = true
    obfuscate = true
    optimizationPasses = 10
    modVersion = version.toString()
}

dependencies {
    implementation(project(":commons"))
    implementation("dev.matswuuu.simulator:mod:1.0.0-SNAPSHOT")
    implementation("dev.matswuuu.simulator:pet-mod:1.0.0-SNAPSHOT")
    implementation("dev.matswuuu.simulator:aura-mod:1.0.0-SNAPSHOT")
}

tasks {
    compileJava {
        dependsOn("clean")
    }

    build {
        dependsOn(":commons:jar")
        dependsOn("bundle")
        bundle.get()
    }

    jar {
        duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    }
}


afterEvaluate {
    tasks.named<gg.cristalix.bundler.BundlerTask>("bundle") {
        printusage(project.layout.buildDirectory.file("usage.txt").get().asFile)
        printmapping(project.layout.buildDirectory.file("mapping.txt").get().asFile)
        printconfiguration(project.layout.buildDirectory.file("proguard-configuration.txt").get().asFile)

        // Remove validation annotations from commons classes bundled into the mod.
        // The client does not need jakarta classes, and annotation attributes are the only expected usages.
        dontwarn("jakarta.**")
        dontnote("jakarta.**")
        doFirst {
            keepattributes()
            keepattributes("!AnnotationDefault,!RuntimeVisibleAnnotations,!RuntimeInvisibleAnnotations,!RuntimeVisibleParameterAnnotations,!RuntimeInvisibleParameterAnnotations,*")
        }

        // Keep field names
        keepclassmembernames(
            """
            class ** {
                <fields>;
            }
            """.trimIndent()
        )

        // Keep all lambdas (Therefore all fields will be kept too)
        // Fixes "throw null"
        keepclassmembers("""
            class * {
                synthetic <methods>;
            }
        """.trimIndent())
        keepclasseswithmembers("""
            class * {
                synthetic <methods>;
            }
        """.trimIndent())
    }
}
