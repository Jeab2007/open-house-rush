import java.nio.file.FileAlreadyExistsException
import java.nio.file.Files
import java.util.UUID

plugins {
    application
    id("org.openjfx.javafxplugin") version "0.1.0"
}

group = "org.example"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}

javafx {
    version = "25.0.4"
    modules("javafx.controls", "javafx.media")
}

application {
    mainModule.set("openhouse.rush")
    mainClass.set("org.example.Main")
    applicationDefaultJvmArgs = listOf("--enable-native-access=javafx.graphics,javafx.media")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

dependencies {
    testImplementation(platform("org.junit:junit-bom:6.0.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}

// javac and Java workers split Unix source/module paths on ':' (e.g. the 2:1 folder).
// Give the tools a second name for the same project, including its real build directory.
if (File.pathSeparatorChar in projectDir.absolutePath) {
    val id = UUID.nameUUIDFromBytes(projectDir.absolutePath.toByteArray())
    val link = gradle.gradleUserHomeDir.resolve("project-paths/$id").toPath()
    Files.createDirectories(link.parent)
    try {
        Files.createSymbolicLink(link, projectDir.toPath())
    } catch (_: FileAlreadyExistsException) {
        require(Files.isSameFile(link, projectDir.toPath()))
    }
    val root = link.toFile()
    layout.buildDirectory.set(root.resolve("build"))
    for (sourceSet in sourceSets) {
        sourceSet.java.setSrcDirs(listOf(root.resolve("src/${sourceSet.name}/java")))
        sourceSet.resources.setSrcDirs(listOf(root.resolve("src/${sourceSet.name}/resources")))
    }
}
