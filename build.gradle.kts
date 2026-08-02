plugins {
    java
    id("org.hidetake.ssh") version "2.12.0"
}

allprojects {
    group = "dev.matswuuu.simulator.alien"
    version = "1.0.0-SNAPSHOT"

    apply {
        plugin("java")
        from("${rootProject.projectDir}/deployment.gradle")
    }

    repositories {
        mavenLocal()
        mavenCentral()
        maven {
            url = uri("https://repo.c7x.dev/repository/maven-public")
            credentials {
                username = getValue("REPO_USERNAME")
                password = getValue("REPO_PASSWORD")
            }
        }
    }

    dependencies {
        compileOnly(rootProject.libs.lombok)
        annotationProcessor(rootProject.libs.lombok)
    }

    tasks {
        compileJava {
            options.apply {
                encoding = "UTF-8"
                compilerArgs.add("-Xlint:-options")
                compilerArgs.add("-Xlint:unchecked")
                compilerArgs.add("-Xlint:deprecation")
            }
        }

        jar {
            duplicatesStrategy = DuplicatesStrategy.EXCLUDE
            exclude("META-INF/*.SF", "META-INF/*.DSA","META-INF/*.RSA")
            from(configurations.runtimeClasspath.get().map { if (it.isDirectory) it else zipTree(it) })
        }
    }

    if (name.endsWith("plugin")) {
        afterEvaluate {
            tasks {
                val baseTag = "registry.gitlab.com/cristalix/butowka/matswuuu/simulators/alien-simulator/${project.ext["dockerName"]}"
                val tagLatest = "$baseTag:latest"

                register<Exec>("dockerBuild") {
                    group = "docker"

                    environment("REPO_USERNAME", getValue("REPO_USERNAME"))
                    environment("REPO_PASSWORD", getValue("REPO_PASSWORD"))
                    val repoId = "c7x-repo"
                    println(project.name)
                    commandLine(
                        "docker",
                        "build",
                        "-t", tagLatest,
                        "-f", "${rootProject.projectDir.absolutePath}/docker/plugin/Dockerfile",
                        "--build-arg", "MODULE=${project.name}",
                        "--build-arg", "REPO_ID=$repoId",
                        "--secret", "id=repo_user,env=REPO_USERNAME",
                        "--secret", "id=repo_password,env=REPO_PASSWORD",
                        "${rootProject.projectDir.absolutePath}"
                    )
                }
                register<Exec>("dockerPush") {
                    group = "docker"
                    dependsOn("dockerBuild")
                    commandLine("docker", "push", tagLatest)
                }
            }
        }
    }
}

fun getValue(key: String): String {
    return providers.gradleProperty(key)
        .map { it.split(",") }.get()
        .firstNotNullOfOrNull {
                key -> System.getenv(key) ?: findProperty(key) as? String
        } ?: throw IllegalArgumentException("Value not found for keys: keys")
}
