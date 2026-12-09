import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

plugins {
    id("net.fabricmc.fabric-loom") version "1.14-SNAPSHOT"
    `maven-publish`
}

group = "dev.lumenmc"
version = "${property("mod.version")}+${property("deps.minecraft")}"
base.archivesName = "lumenstackableshulkers"

dependencies {
    minecraft("com.mojang:minecraft:${property("deps.minecraft")}")
    implementation("net.fabricmc:fabric-loader:${property("deps.fabric_loader")}")
    implementation("net.fabricmc.fabric-api:fabric-api:${property("deps.fabric_api")}")
    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("net.fabricmc:fabric-loader-junit:0.19.5")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

// Tests run inside a client-side Fabric class loader, so the client mixins are really applied (no window).
tasks.test {
    useJUnitPlatform()
    systemProperty("fabric.side", "client")
    workingDir = layout.buildDirectory.dir("junit-run").get().asFile
    doFirst { workingDir.mkdirs() }
}

fabricApi {
    configureTests {
        createSourceSet = true
        modId = "lumenstackableshulkers-gametest"
        enableGameTests = false
        enableClientGameTests = false
        eula = true
        clearRunDirectory = true
    }
}

java {
    withSourcesJar()
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}

tasks.processResources {
    inputs.property("version", project.version)
    filesMatching("fabric.mod.json") { expand("version" to project.version) }
}

loom {
    runs {
        create("serverTest") {
            server()
            name = "Server test"
            runDir = "build/servertest-run"
            source(sourceSets["gametest"])
            property("lumenstackableshulkers.servertest", "true")
            ideConfigGenerated(false)
        }
    }
}

// Migration test: one world, several server runs (see MigrationTest). Test port 25863, never the default.
val migrationDir = layout.buildDirectory.dir("migration-run")
val migrationPhases = listOf("Write", "Read64", "Read16", "Read1", "Final")
migrationPhases.forEach { ph ->
    loom.runs.create("migration$ph") {
        server()
        name = "Migration $ph"
        runDir = "build/migration-run"
        source(sourceSets["gametest"])
        property("lumenstackableshulkers.phase", if (ph == "Final") "final" else ph.lowercase())
        ideConfigGenerated(false)
    }
}
tasks.register("prepareMigrationTest") {
    doFirst {
        val d = migrationDir.get().asFile
        d.deleteRecursively()
        d.mkdirs()
        File(d, "eula.txt").writeText("eula=true\n")
        File(d, "server.properties").writeText(
            "online-mode=false\nserver-port=25863\nlevel-type=minecraft\\:flat\nspawn-protection=0\nview-distance=4\n" +
            "simulation-distance=4\nspawn-monsters=false\nspawn-animals=false\ngenerate-structures=false\n" +
            "level-name=world\nmax-tick-time=-1\n")
        File(d, "config").mkdirs()
        File(d, "config/stackableshulkers.json").writeText("{\"stackSize\": 64}")
    }
}
val configFor = mapOf("Read16" to "{\"stackSize\": 16}", "Read1" to "{\"stackSize\": 1}", "Final" to "{\"stackSize\": 64}")
migrationPhases.forEachIndexed { idx, ph ->
    tasks.matching { it.name == "runMigration$ph" }.configureEach {
        if (idx == 0) dependsOn("prepareMigrationTest") else mustRunAfter("runMigration${migrationPhases[idx - 1]}")
        configFor[ph]?.let { cfg -> doFirst { File(migrationDir.get().asFile, "config/lumenstackableshulkers.json").writeText(cfg) } }
    }
}
tasks.register("runMigrationTest") {
    migrationPhases.forEach { dependsOn("runMigration$it") }
}

// Coexistence test: a stand-in jar with the OLD mod id (no mixins) sits in mods/; this mod must disable itself, not crash.
val conflictDir = layout.buildDirectory.dir("conflict-run")
loom.runs.create("conflict") {
    server()
    name = "Conflict"
    runDir = "build/conflict-run"
    source(sourceSets["gametest"])
    property("lumenstackableshulkers.phase", "conflict")
    ideConfigGenerated(false)
}
tasks.matching { it.name == "runConflict" }.configureEach {
    doFirst {
        val d = conflictDir.get().asFile
        d.deleteRecursively()
        File(d, "mods").mkdirs()
        File(d, "eula.txt").writeText("eula=true\n")
        File(d, "server.properties").writeText("online-mode=false\nserver-port=25863\nlevel-type=minecraft\\:flat\nview-distance=4\nsimulation-distance=4\nmax-tick-time=-1\n")
        val jar = File(d, "mods/stackableshulkers-standin.jar")
        ZipOutputStream(jar.outputStream()).use { z ->
            z.putNextEntry(ZipEntry("fabric.mod.json"))
            z.write("{\"schemaVersion\":1,\"id\":\"stackableshulkers\",\"version\":\"0.1.1+26.3\",\"name\":\"old stand-in\"}".toByteArray())
            z.closeEntry()
        }
    }
}

// Headless dedicated-server test: real tick loop, exits non-zero on failure.
tasks.register("prepareServerTest") {
    val dir = layout.buildDirectory.dir("servertest-run")
    doFirst {
        val d = dir.get().asFile
        d.mkdirs()
        File(d, "eula.txt").writeText("eula=true\n")
        File(d, "server.properties").writeText(
            "online-mode=false\nlevel-type=minecraft\\:flat\nspawn-protection=0\nview-distance=4\n" +
            "simulation-distance=4\nspawn-monsters=false\nspawn-animals=false\ngenerate-structures=false\n" +
            "level-name=world\nmax-tick-time=-1\nserver-port=25863\n")
        File(d, "world").deleteRecursively()
        File(d, "config").deleteRecursively()
    }
}
tasks.matching { it.name == "runServerTest" }.configureEach { dependsOn("prepareServerTest") }
