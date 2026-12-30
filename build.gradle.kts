import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("net.fabricmc.fabric-loom")
    kotlin("jvm")
}

val minecraftVersion = property("minecraft_version") as String
val minecraftDependency = property("minecraft_dependency") as String
val loaderVersion = property("loader_version") as String
val fabricKotlinVersion = property("fabric_kotlin_version") as String
val buildNumber = property("build_number") as String

val minecraftParts = minecraftVersion.split(".").toMutableList()
if (minecraftParts.size > 3 || minecraftParts.any { it.toIntOrNull() == null }) {
    throw GradleException("minecraft_version must be a release like 26.3, got $minecraftVersion")
}
while (minecraftParts.size < 3) {
    minecraftParts.add("0")
}
version = "${minecraftParts.joinToString(".")}.$buildNumber"

loom {
    mods {
        register("xptome") {
            sourceSet(sourceSets.main.get())
        }
    }
}

dependencies {
    minecraft("com.mojang:minecraft:$minecraftVersion")
    implementation("net.fabricmc:fabric-loader:$loaderVersion")
    implementation("net.fabricmc:fabric-language-kotlin:$fabricKotlinVersion")
    testImplementation(kotlin("test"))
}

tasks.test {
    useJUnitPlatform()
}

tasks.processResources {
    val modVersion = project.version.toString()
    inputs.property("version", modVersion)
    inputs.property("minecraftDependency", minecraftDependency)
    inputs.property("loaderVersion", loaderVersion)
    inputs.property("fabricKotlinVersion", fabricKotlinVersion)

    filesMatching("fabric.mod.json") {
        expand(
            "version" to modVersion,
            "minecraft_dependency" to minecraftDependency,
            "loader_version" to loaderVersion,
            "fabric_kotlin_version" to fabricKotlinVersion,
        )
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(25)
    options.encoding = "UTF-8"
}

java {
    withSourcesJar()
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_25)
    }
}

tasks.jar {
    val projectName = project.name
    inputs.property("projectName", projectName)
    from("LICENSE") {
        rename { "${it}_$projectName" }
    }
}
