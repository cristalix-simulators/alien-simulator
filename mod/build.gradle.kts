import org.objectweb.asm.AnnotationVisitor
import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassVisitor
import org.objectweb.asm.ClassWriter
import org.objectweb.asm.MethodVisitor
import org.objectweb.asm.FieldVisitor
import org.objectweb.asm.Opcodes
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

buildscript {
    repositories {
        mavenCentral()
    }
    dependencies {
        classpath("org.ow2.asm:asm:9.7")
    }
}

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

// ProGuard merges its default keepattributes with ours (first match wins), so debug
// tables and annotation attributes cannot be dropped reliably from configuration alone.
// This post-pass guarantees LineNumberTable/LocalVariableTable and all annotation
// attributes are stripped from every bundled class.
fun stripDebugAttributes(bytes: ByteArray): ByteArray {
    val reader = ClassReader(bytes)
    val writer = ClassWriter(reader, 0)
    reader.accept(object : ClassVisitor(Opcodes.ASM9, writer) {
        override fun visitAnnotation(descriptor: String?, visible: Boolean) = null
        override fun visitTypeAnnotation(
            typeRef: Int,
            typePath: org.objectweb.asm.TypePath?,
            descriptor: String?,
            visible: Boolean
        ) = null

        override fun visitField(
            access: Int,
            name: String?,
            descriptor: String?,
            signature: String?,
            value: Any?
        ): org.objectweb.asm.FieldVisitor {
            val delegate = super.visitField(access, name, descriptor, signature, value)
            return object : FieldVisitor(Opcodes.ASM9, delegate) {
                override fun visitAnnotation(descriptor: String?, visible: Boolean) = null
                override fun visitTypeAnnotation(
                    typeRef: Int,
                    typePath: org.objectweb.asm.TypePath?,
                    descriptor: String?,
                    visible: Boolean
                ) = null
            }
        }

        override fun visitMethod(
            access: Int,
            name: String?,
            descriptor: String?,
            signature: String?,
            exceptions: Array<out String>?
        ): MethodVisitor {
            val delegate = super.visitMethod(access, name, descriptor, signature, exceptions)
            return object : MethodVisitor(Opcodes.ASM9, delegate) {
                override fun visitLineNumber(line: Int, start: org.objectweb.asm.Label) = Unit
                override fun visitAnnotation(descriptor: String?, visible: Boolean) = null
                override fun visitTypeAnnotation(
                    typeRef: Int,
                    typePath: org.objectweb.asm.TypePath?,
                    descriptor: String?,
                    visible: Boolean
                ) = null
                override fun visitParameterAnnotation(
                    parameter: Int,
                    descriptor: String?,
                    visible: Boolean
                ) = null
                override fun visitLocalVariable(
                    name: String?, descriptor: String?, signature: String?,
                    start: org.objectweb.asm.Label, end: org.objectweb.asm.Label, index: Int
                ) = Unit
            }
        }
    }, 0)
    return writer.toByteArray()
}

tasks {
    compileJava {
        dependsOn("clean")
    }

    build {
        dependsOn(":commons:jar")
        dependsOn("bundle", "stripBundleDebugInfo")
        bundle.get()
    }

    register("stripBundleDebugInfo") {
        group = "build"
        description = "Strips debug attributes from the bundled mod jar."
        dependsOn("bundle")

        val jarFile = layout.buildDirectory.file("libs/${project.name}-bundle-${project.version}.jar")
        inputs.file(jarFile)
        outputs.file(jarFile)

        doLast {
            val jar = jarFile.get().asFile
            val tmp = File.createTempFile(jar.nameWithoutExtension, ".jar", jar.parentFile)
            ZipInputStream(jar.inputStream().buffered()).use { input ->
                ZipOutputStream(tmp.outputStream().buffered()).use { output ->
                    var entry = input.nextEntry
                    while (entry != null) {
                        val bytes = input.readBytes()
                        val stripped = if (entry.name.endsWith(".class")) stripDebugAttributes(bytes) else bytes
                        val copy = ZipEntry(entry.name).apply { time = entry.time }
                        output.putNextEntry(copy)
                        output.write(stripped)
                        output.closeEntry()
                        entry = input.nextEntry
                    }
                }
            }
            tmp.copyTo(jar, overwrite = true)
            tmp.delete()
        }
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
        printseeds(project.layout.buildDirectory.file("seeds.txt").get().asFile)

        // Remove validation annotations from commons classes bundled into the mod.
        // The client does not need jakarta classes, and annotation attributes are the only expected usages.
        dontwarn("jakarta.**")
        dontnote("jakarta.**")

        // Drop debug tables (LineNumberTable, LocalVariableTable, LocalVariableTypeTable) for size,
        // keep Signature/SourceFile/InnerClasses/EnclosingMethod for reflective access and getSimpleName.
        doFirst {
            keepattributes(
                "!AnnotationDefault,!RuntimeVisibleAnnotations,!RuntimeInvisibleAnnotations," +
                    "!RuntimeVisibleParameterAnnotations,!RuntimeInvisibleParameterAnnotations," +
                    "Signature,SourceFile,InnerClasses,EnclosingMethod"
            )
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
