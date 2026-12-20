import org.apache.tools.ant.filters.ReplaceTokens
import org.jetbrains.kotlin.com.google.gson.Gson
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion

val modID = "marisa"
val jarFile = "$buildDir/libs/${modID}.jar"
val changeBBCode by lazy { File("docs/changelog/changelog.bbcode").readText() }
val changeSts by lazy { File("docs/changelog/changelog.sts.txt").readText() }

val userSteamDir = property("userSteamDir") ?: throw error("userSteamDir is not set")
val gameDir = "$userSteamDir/common/SlayTheSpire"

/** [store link](https://store.steampowered.com/app/646570/Slay_the_Spire/) */
val gameSteamId = 646570

/** [workshop link](https://steamcommunity.com/sharedfiles/filedetails?id=1605833019) */
val baseModId = 1605833019

/** [workshop link](https://steamcommunity.com/sharedfiles/filedetails?id=1605060445) */
val modTheSpireId = 1605060445

/** [workshop link](https://steamcommunity.com/sharedfiles/filedetails?id=2902980404) */
val marisaModId = 2902980404

val workShopDir = "$userSteamDir/workshop/content/$gameSteamId"
val modTheSpireDir = "$workShopDir/$modTheSpireId"
val basemodDir = "$workShopDir/$baseModId"

println(
    """
        userSteamDir: $userSteamDir
        gameDir: $gameDir
        basemodDir: $basemodDir
        modTheSpireDir: $modTheSpireDir
    """.trimIndent()
)

buildscript {
    repositories { mavenCentral() }

    dependencies {
        classpath(kotlin("gradle-plugin", version = "1.3.31"))
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_1_8
    targetCompatibility = JavaVersion.VERSION_1_8
}

kotlin {
    sourceSets.all {
        languageSettings {
            languageVersion = "2.0"
        }
    }
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_1_8)
    }
}

// The game runs the kotlin-stdlib 1.4.10 that ModTheSpire ships; newer API fails with NoClassDefFoundError.
tasks.compileKotlin {
    compilerOptions.apiVersion.set(KotlinVersion.KOTLIN_1_4)
}

plugins {
    application
    java
    kotlin("jvm") version "2.0.0"
    id("io.gitlab.arturbosch.detekt") version "1.23.7"
}

detekt {
    config.setFrom("detekt.yml")
}

// The rules need the types of the game, which only detektMain reads.
tasks.detekt { enabled = false }
tasks.check { dependsOn("detektMain") }

repositories {
    mavenCentral()
    gradlePluginPortal()
}

/** Game classes with `@Nullable` members, which Kotlin makes the mod check for null. */
val nullableGame = layout.buildDirectory.file("nullable/nullable.jar")

dependencies {
    implementation(kotlin("reflect"))
    implementation(kotlin("stdlib-jdk8"))

    // Before the game, so that the compiler reads these classes from here. The mod jar does not contain them.
    compileOnly(files(nullableGame).builtBy("annotateNullable"))
    compileOnly("com.google.code.gson:gson:2.10.1")
    compileOnly(files("$gameDir/desktop-1.0.jar"))
    compileOnly(fileTree(modTheSpireDir))
    compileOnly(fileTree(basemodDir))

    testImplementation(platform("org.junit:junit-bom:5.10.2"))
    testImplementation(kotlin("test-junit5"))
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation(files("$gameDir/desktop-1.0.jar"))
    testImplementation(fileTree(modTheSpireDir))
    testImplementation(fileTree(basemodDir))
}

val gameJava = "$gameDir/jre/bin/java"

/** Holds only tools that write game classes, so that editing a test does not patch the game again. */
val patcher: SourceSet by sourceSets.creating
dependencies {
    "patcherImplementation"(kotlin("stdlib-jdk8"))
    "patcherCompileOnly"(fileTree(modTheSpireDir))
}

val patcherClasspath = patcher.output.classesDirs + files("$modTheSpireDir/ModTheSpire.jar", "$gameDir/desktop-1.0.jar") +
    configurations["patcherRuntimeClasspath"].filter { it.name.startsWith("kotlin-stdlib") || it.name.startsWith("annotations") }

tasks.register<JavaExec>("annotateNullable") {
    description = "Writes the game classes that have nullable members, for the Kotlin compiler."
    executable = gameJava
    mainClass.set("marisa.compile.AnnotateNullableKt")
    classpath = patcherClasspath
    outputs.file(nullableGame)
    argumentProviders.add { listOf(nullableGame.get().asFile.path, "$gameDir/desktop-1.0.jar") }
}

val patchedGame = layout.buildDirectory.dir("patched")

val testModInfo by tasks.registering {
    description = "Writes a ModTheSpire.json for tests that does not need the generated changelog."
    val info = layout.buildDirectory.file("test-mod-info/ModTheSpire.json")
    outputs.file(info)
    doLast { info.get().asFile.writeText(gson.toJson(ModTheSpire(modID, version = "0.0.0"))) }
}

val testModJar by tasks.registering(Jar::class) {
    description = "Builds the mod jar that tests load."
    archiveFileName.set("$modID.jar")
    destinationDirectory.set(layout.buildDirectory.dir("test-mod"))
    from(sourceSets.main.get().output) { exclude("ModTheSpire.json") }
    // Patches that only tests apply, such as caches of what every fight loads again.
    from(sourceSets.test.get().output) { include("marisa/testing/patches/**") }
    from(testModInfo)
}

val testMods = files("$basemodDir/BaseMod.jar", testModJar)

val patchGame by tasks.registering(JavaExec::class) {
    description = "Writes the game classes as BaseMod and this mod patch them, for tests."
    executable = gameJava
    mainClass.set("marisa.testing.PatchGameKt")
    workingDir(layout.buildDirectory)
    classpath = patcherClasspath
    inputs.files(testMods)
    outputs.dir(patchedGame)
    argumentProviders.add { listOf(patchedGame.get().asFile.path, "$gameDir/desktop-1.0.jar") + testMods.map { it.path } }
}

tasks.test {
    dependsOn(patchGame)
    executable = gameJava
    // The game runs without -ea.
    enableAssertions = false
    classpath = patchedGame.get().files("desktop-1.0.jar", "corepatches.jar") + classpath
    useJUnitPlatform()
    workingDir(layout.buildDirectory.dir("test-workdir"))
    // ModTheSpire and the game write configs and preferences under these.
    systemProperty("user.home", layout.buildDirectory.dir("test-workdir").get().asFile.path)
    systemProperty("snapshots", file("src/test/snapshots").absolutePath)
    inputs.files(testMods)
    jvmArgumentProviders.add { listOf("-Dmods=" + testMods.joinToString(File.pathSeparator)) }
    inputs.dir("src/test/snapshots")
    doFirst {
        workingDir.mkdirs()
    }
}

sourceSets {
    main {
        kotlin {
            srcDir("src/main/kotlin")
        }
        resources {
            srcDir("src/main/resources")
            exclude("**/*.ts", "**/deno.*", "schemas/**")
        }
    }
}

@Suppress("PropertyName", "LongLine")
data class ModTheSpire(
    val modid: String,
    val name: String = "Marisa: Continued (霧雨 魔理沙)",
    val description: String = "Adds Marisa (霧雨 魔理沙) from Touhou Project as a new playable character.",
    val version: String,
    val sts_version: String = "12-01-2022",
    val mts_version: String = "3.30.0",
    val author_list: List<String> = listOf("Flynn", "Hell", "Hohner257", "Samsara", "scarf005"),
    val credits: String = "Original mod: https://steamcommunity.com/sharedfiles/filedetails/?id=1614104912",
    val dependencies: List<String> = listOf("basemod"),
)

data class Config(
    val steamPublishedID: Long = 2902980404,
    val title: String = "Marisa: Continued",
    val description: String = File("docs/workshop.bbcode").readText(),
    val visibility: String = "public",
    val changeNote: String,
    val tags: List<String> = listOf(
        "Touhou",
        "Character",
        "Marisa",
        "Kirisame Marisa",
        "English",
        "Simplified Chinese",
        "Traditional Chinese",
        "French",
        "Korean",
        "Japanese",
        "Spanish - Spain",
        "Polish",
        "Turkish"
    ),
)

val gson: Gson = Gson().newBuilder().disableHtmlEscaping().setPrettyPrinting().create()
val configFile = file("src/main/resources/ModTheSpire.json")

val tokens = mapOf("modId" to modID)

tasks.processResources {
    mustRunAfter("modthespire")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    filteringCharset = "UTF-8"
    val expansion: FileCopyDetails.() -> Unit = {
        filter(
            ReplaceTokens::class,
            "tokens" to tokens,
            "beginToken" to "\${",
            "endToken" to "}",
        )
    }
    filesMatching("ModTheSpire.json", expansion)
    filesMatching("${modID}/localization/**/*.json", expansion)
}

tasks.register("modthespire") {
    description = "Generates ModTheSpire.json"

    doLast {
        val config = ModTheSpire(
            modID,
            description = """
                |Adds Marisa (霧雨 魔理沙) from Touhou Project as a new playable character.
                |
                |${changeSts}
                """.trimMargin(),
            version = File("docs/changelog/version.txt").readText().trim()
        )

        configFile.writeText(gson.toJson(config) + "\n")
    }
}

tasks.jar {
    description = "Builds the mod jar file."
    archiveFileName.set("${modID}.jar")

    dependsOn("modthespire")
    from(sourceSets.main.get().output)
    println("built jar!")
}

tasks.register("hardlink") {
    description = "Creates hard link for release on steam directory."
    exec {
        commandLine("deno", "task", "--quiet", "link", "--quiet")
    }
}

tasks.register("changelog") {
    description = "Write changelog to steam workshop description"

    dependsOn("hardlink", tasks.jar)
    file("$gameDir/${modID}/config.json")
        .writeText(gson.toJson(Config(changeNote = changeBBCode)) + "\n")
}
