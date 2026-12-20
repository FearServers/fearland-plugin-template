plugins {
    java
}

group = "br.fearland"
version = property("plugin.version").toString()

repositories {
    mavenLocal()
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://repo.codemc.io/repository/maven-releases/")
    maven("https://repo.xenondevs.xyz/releases")
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of((findProperty("java.version") as String).toInt()))
    }
}

dependencies {
    // FearLand core is provided at runtime by the fearland-api jar and must never be bundled.
    compileOnly("br.fearland:core:${property("fearland.version")}")
    compileOnly("br.fearland:paper:${property("fearland.version")}")
    compileOnly("io.papermc.paper:paper-api:${property("paper.api.version")}")
    compileOnly("dev.jorel:commandapi-paper-core:${property("commandapi.version")}")
    compileOnly("org.jetbrains:annotations:26.0.2")

    testImplementation("br.fearland:core:${property("fearland.version")}")
    testImplementation("org.junit.jupiter:junit-jupiter:5.10.2")
    testImplementation("org.assertj:assertj-core:3.27.3")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.11.4")
}

tasks.test {
    useJUnitPlatform()
}

// Generates a plugin with a new name from this template, builds it and inspects its jar (src/generatorTest, not copied to generated plugins).
val generatorTest = sourceSets.create("generatorTest")
configurations["generatorTestImplementation"].extendsFrom(configurations.testImplementation.get())
configurations["generatorTestRuntimeOnly"].extendsFrom(configurations.testRuntimeOnly.get())
val verifyGenerated = tasks.register<Test>("verifyGenerated") {
    group = "verification"
    description = "Builds a plugin generated from this template with a new name and audits its jar."
    testClassesDirs = generatorTest.output.classesDirs
    classpath = generatorTest.runtimeClasspath
    systemProperty("template.dir", projectDir.absolutePath)
    useJUnitPlatform()
    outputs.upToDateWhen { false }
}
tasks.named("check") { dependsOn(verifyGenerated) }

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

tasks.processResources {
    val props = mapOf("version" to project.version.toString())
    inputs.properties(props)
    filesMatching("plugin.yml") { expand(props) }
}

tasks.jar {
    archiveBaseName.set(rootProject.name)
    archiveVersion.set(project.version.toString())
    archiveClassifier.set("")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    dependsOn(configurations.runtimeClasspath)
    from({ configurations.runtimeClasspath.get().map { if (it.isDirectory) it else zipTree(it) } })
}

// Fails the build if the jar bundles what fearland-api or Paper provide at runtime, or lacks the plugin's own entries.
tasks.register("auditJarContents") {
    group = "verification"
    description = "Verifies the jar does not bundle runtime-provided classes and holds the main class and bundled configuration."
    dependsOn(tasks.jar)

    doLast {
        val jarFile = tasks.jar.get().archiveFile.get().asFile
        val present = mutableListOf<String>()
        zipTree(jarFile).visit { if (!isDirectory) present += path }

        val forbiddenPrefixes = listOf(
            "br/fearland/core/", "br/fearland/paper/", "br/fearland/runtime/", "br/fearland/libs/",
            "dev/jorel/commandapi/", "org/junit/",
        )
        val forbidden = present.filter { entry -> forbiddenPrefixes.any { entry.startsWith(it) } }
        if (forbidden.isNotEmpty()) {
            throw GradleException("Jar contains forbidden runtime classes:\n" + forbidden.joinToString("\n"))
        }

        val mainClass = zipTree(jarFile).matching { include("plugin.yml") }.singleFile.readLines()
            .firstNotNullOfOrNull { Regex("^main:\\s*(\\S+)").find(it)?.groupValues?.get(1) }
            ?: throw GradleException("plugin.yml has no main")
        val required = listOf(mainClass.replace('.', '/') + ".class", "plugin.yml", "config.yml", "messages.yml")
        val missing = required.filterNot { present.contains(it) }
        if (missing.isNotEmpty()) {
            throw GradleException("Jar is missing required entries:\n" + missing.joinToString("\n"))
        }
    }
}

tasks.named("build") { dependsOn("auditJarContents") }

// Deploy button (IDE Gradle panel > deployment): runs `fl deploy --force-send` from this directory. It builds the working tree here (fl runs
// the Gradle build itself, so this task has no build dependency), sends it over ssh and installs it on staging: no commit, push or GitHub
// Actions. Not part of build/check. `-PnoRestart` installs without restarting the servers.
tasks.register<Exec>("deployStaging") {
    group = "deployment"
    description = "Builds the working tree and installs it on staging over ssh (runs `fl deploy --force-send`)"
    workingDir = projectDir
    val flArgs = listOf("deploy", "--force-send") + if (project.hasProperty("noRestart")) listOf("--no-restart") else listOf()
    commandLine(
        if (System.getProperty("os.name").startsWith("Windows")) listOf("cmd", "/C", "..\\..\\tools\\fl.cmd") + flArgs
        else listOf(file("../../tools/fl").path) + flArgs
    )
}
