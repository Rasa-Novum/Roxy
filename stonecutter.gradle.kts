import me.modmuss50.mpp.ModPublishExtension
import me.modmuss50.mpp.ReleaseType
import org.gradle.api.tasks.bundling.AbstractArchiveTask
import org.gradle.jvm.tasks.Jar

plugins {
    id("dev.kikugie.stonecutter")
    id("fabric-loom") version "1.16.1" apply false
    id("net.neoforged.moddev") version "2.0.141" apply false
    id("net.neoforged.moddev.legacyforge") version "2.0.141" apply false
    id("me.modmuss50.mod-publish-plugin") version "2.2.1" apply false
}

group = property("mod.group") as String
version = property("mod.version") as String

stonecutter.active("1.21.1-neoforge")

stonecutter {
    parameters {
        val loader = node.metadata.project.substringAfterLast('-')
        constants.match(loader, "fabric", "forge", "neoforge")
        constants["forgelike"] = loader != "fabric"
    }
}

val roxyGlaJar = providers.gradleProperty("roxyGlaJar").map { file(it) }

val macGlaProbe by configurations.creating
val macOsArm64Natives by configurations.creating {
    isTransitive = false
}

repositories {
    mavenCentral()
}

dependencies {
    for (component in listOf("lwjgl", "lwjgl-opengl", "lwjgl-glfw")) {
        add(macGlaProbe.name, "org.lwjgl:$component:3.3.3")
        add(macGlaProbe.name, "org.lwjgl:$component:3.3.3:natives-macos-arm64")
    }
    add(macOsArm64Natives.name, "org.lwjgl:lwjgl-lmdb:3.3.3:natives-macos-arm64")
    add(macOsArm64Natives.name, "org.lwjgl:lwjgl-zstd:3.3.3:natives-macos-arm64")
    add(macOsArm64Natives.name, "org.rocksdb:rocksdbjni:10.2.1")
}

RoxyBuildSupport.registerMacGlaProbeTasks(project, macGlaProbe, roxyGlaJar)
RoxyBuildSupport.registerMacOsArm64NativesTask(project, macOsArm64Natives)

tasks.register("chiseledBuild") {
    group = "build"
    dependsOn(
        ":1.21.1-neoforge:build",
        ":1.21.1-fabric:build",
        ":1.20.1-fabric:build",
        ":1.20.1-forge:build",
        ":1.19.2-forge:build"
    )
}

tasks.register("assemble") {
    group = "build"
    dependsOn(
        ":1.21.1-neoforge:jar",
        ":1.21.1-fabric:remapJar",
        ":1.20.1-fabric:remapJar",
        ":1.20.1-forge:reobfJar",
        ":1.19.2-forge:reobfJar"
    )
}

tasks.register("check") {
    group = "verification"
    dependsOn(
        ":1.21.1-neoforge:check",
        ":1.21.1-fabric:check",
        ":1.20.1-fabric:check",
        ":1.20.1-forge:check",
        ":1.19.2-forge:check"
    )
}

tasks.register("build") {
    group = "build"
    dependsOn("chiseledBuild")
}

subprojects {
    pluginManager.withPlugin("me.modmuss50.mod-publish-plugin") {
        afterEvaluate {
            val mc = property("deps.minecraft").toString()
            val loader = project.name.substringAfterLast('-')
            val loaderLabel = when (loader) {
                "neoforge" -> "NeoForge"
                "fabric" -> "Fabric"
                "forge" -> "Forge"
                else -> loader
            }
            extensions.configure<ModPublishExtension> {
                file.set(when (loader) {
                    "fabric" -> tasks.named<AbstractArchiveTask>("remapJar").flatMap { it.archiveFile }
                    "forge" -> tasks.named<AbstractArchiveTask>("reobfJar").flatMap { it.archiveFile }
                    else -> tasks.named<Jar>("jar").flatMap { it.archiveFile }
                })
                displayName.set("Roxy ${project.version} ($mc $loaderLabel)")
                version.set("${project.version}+$mc-$loader")
                changelog.set(providers.provider {
                    val f = rootProject.file("CHANGELOG.md")
                    if (f.exists()) f.readText().trim() else ""
                })
                type.set(providers.gradleProperty("publish.type").map {
                    when (it.lowercase()) {
                        "alpha" -> ReleaseType.ALPHA
                        "beta" -> ReleaseType.BETA
                        "stable", "release" -> ReleaseType.STABLE
                        else -> throw IllegalArgumentException("Unknown publish.type: $it")
                    }
                }.orElse(if (project.version.toString().contains("-")) ReleaseType.BETA else ReleaseType.STABLE))
                modLoaders.add(loader)
                dryRun.set(providers.gradleProperty("publish.dryRun").map(String::toBoolean).orElse(false))

                val modrinthId = findProperty("publish.modrinth_id")?.toString()?.trim().orEmpty()
                if (modrinthId.isNotEmpty()) {
                    modrinth {
                        projectId.set(modrinthId)
                        accessToken.set(providers.environmentVariable("MODRINTH_TOKEN"))
                        minecraftVersions.add(mc)
                        if (loader == "forge") {
                            optional {
                                slug.set("voxy")
                                version.set("H3w2nVdU")
                            }
                        } else {
                            requires {
                                slug.set("voxy")
                                version.set("H3w2nVdU")
                            }
                        }
                        when (loader) {
                            "fabric" -> {
                                requires("fabric-api", "sodium")
                                optional("iris", "modmenu")
                                if (mc == "1.20.1") optional("embeddium")
                            }
                            "neoforge" -> {
                                requires("sodium", "forgified-fabric-api")
                                optional("iris")
                            }
                            "forge" -> {
                                requires("embeddium")
                                optional("oculus")
                            }
                        }
                    }
                }
                val curseforgeId = findProperty("publish.curseforge_id")?.toString()?.trim().orEmpty()
                if (curseforgeId.isNotEmpty()) {
                    curseforge {
                        projectId.set(curseforgeId)
                        accessToken.set(providers.environmentVariable("CURSEFORGE_TOKEN"))
                        minecraftVersions.add(mc)
                        client.set(true)
                        server.set(false)
                        when (loader) {
                            "fabric" -> {
                                requires("fabric-api", "sodium")
                                optional("irisshaders", "modmenu")
                                if (mc == "1.20.1") optional("embeddium")
                            }
                            "neoforge" -> {
                                requires("sodium", "forgified-fabric-api")
                                optional("irisshaders")
                            }
                            "forge" -> {
                                requires("embeddium")
                                optional("oculus")
                            }
                        }
                    }
                }
            }
        }
    }
}
