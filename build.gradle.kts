import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar

plugins {
    id("java")
    id("com.github.johnrengelman.shadow") version "8.1.1"
}

group = "fr.arnaud"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
    mavenLocal()

    maven("https://maven.enginehub.org/repo/")
    maven("https://repo.codemc.org/repository/maven-public/")
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(11))
}

dependencies {
    testImplementation(platform("org.junit:junit-bom:5.10.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

    compileOnly(files("/Users/arnaud/Desktop/Documents/Developpment/Java/Utils/spigot-1.13.2.jar"))
    compileOnly("com.sk89q.worldedit:worldedit-bukkit:7.2.14")
    compileOnly("de.tr7zw:item-nbt-api-plugin:2.15.2")

    implementation("org.postgresql:postgresql:42.7.8")
    implementation("com.zaxxer:HikariCP:7.0.2")
}

tasks.named<ShadowJar>("shadowJar") {
    archiveClassifier.set("")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}

tasks.register<Copy>("copyToServer") {
    dependsOn(tasks.named("shadowJar"))

    val serverPluginFolder = file("/Users/arnaud/Desktop/Documents/Developpment/Minecraft Servers/1.13.2/plugins")
    from(tasks.named<ShadowJar>("shadowJar").flatMap { it.archiveFile })
    into(serverPluginFolder)
}