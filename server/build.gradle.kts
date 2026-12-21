import org.gradle.api.tasks.Copy

plugins {
    alias(wip.plugins.kotlinJvm)
    alias(wip.plugins.kotlinSerialization)
    application
    id("io.github.youndie.sborka.jvm")
    id("io.github.youndie.sborka.lint")
    // Mutation testing (kaputt, through sborka): nothing is instrumented until `mutationTest` is
    // named; then the lines changed since origin/main are. docs/README.md, «Mutation testing».
    id("io.github.youndie.sborka.mutation")
}

dependencies {
    implementation(project(":resolver"))

    // The platform, so kompot-core cannot resolve beside a kompot-standard from another publish.
    implementation(platform(libs.kompot.bom))
    implementation(libs.kompot.core)
    implementation(libs.kompot.standard)
    implementation(libs.kompot.ktor)
    implementation(libs.kompot.forms)
    implementation(libs.form.core)
    implementation(libs.kompot.realtime)
    implementation(libs.kompot.realtime.server)

    implementation(libs.ktor.client.cio)
    implementation(libs.ktor.server.core)
    implementation(libs.ktor.server.cio)
    implementation(libs.ktor.server.status.pages)
    implementation(libs.ktor.server.cors)

    testImplementation(kotlin("test"))
    testImplementation(libs.ktor.server.test.host)
    testImplementation(testFixtures(project(":reader")))
    testImplementation(libs.kotlinx.coroutines.test)
}

// 21, with its neighbours. It was 25, and not by choice: kompot published class file version 69 and
// said so nowhere. That was reported by this repository's own check, fixed upstream, and 0.29.0.56
// publishes class file 61 with `org.gradle.jvm.version: 17` beside it — so the constraint is gone and
// carrying it forward would only impose proba's floor on whoever uses the action.

application { mainClass.set("dev.youndie.proba.server.MainKt") }

sourceSets.test { resources.srcDir(rootProject.file("fixtures")) }

/**
 * The token names the server is allowed to say, generated from the one file that defines them.
 *
 * The server names tokens and the web client resolves them, so the vocabulary lives in two languages
 * and must not live in two lists: a name typed out again here would go on compiling after the design
 * renamed it, and the screen would quietly lose its colours instead of failing to build.
 */
val generateTokens by tasks.registering {
    val source = rootProject.file("design/tokens.json")
    val outputDir = layout.buildDirectory.dir("generated/tokens")
    inputs.file(source)
    outputs.dir(outputDir)
    doLast {
        val json = groovy.json.JsonSlurper().parse(source) as Map<*, *>

        @Suppress("UNCHECKED_CAST")
        val colors = ((json["colors"] as Map<String, *>)["light"] as Map<String, String>).keys.sorted()

        @Suppress("UNCHECKED_CAST")
        val typography = (json["typography"] as Map<String, *>).keys.sorted()

        @Suppress("UNCHECKED_CAST")
        val severity = (json["severity"] as Map<String, *>).filterKeys { !it.startsWith("$") }

        fun konst(name: String) = name.split('_').joinToString("") { it.replaceFirstChar(Char::uppercase) }

        val file = outputDir.get().file("dev/youndie/proba/server/ProbaTokens.kt").asFile
        file.parentFile.mkdirs()
        file.writeText(
            buildString {
                appendLine("// Generated from design/tokens.json. Do not edit.")
                appendLine("package dev.youndie.proba.server")
                appendLine()
                appendLine("import io.github.youndie.kompot.ColorToken")
                appendLine("import io.github.youndie.kompot.TypographyToken")
                appendLine()
                appendLine("object Color {")
                colors.forEach { appendLine("    val ${konst(it)} = ColorToken(\"$it\")") }
                appendLine("}")
                appendLine()
                appendLine("object Type {")
                typography.forEach { appendLine("    val ${konst(it)} = TypographyToken(\"$it\")") }
                appendLine("}")
                appendLine()
                appendLine(
                    "enum class SeverityLook(val word: String, val shape: String, val color: ColorToken, val surface: ColorToken) {",
                )
                severity.forEach { (name, value) ->
                    @Suppress("UNCHECKED_CAST")
                    val it = value as Map<String, String>
                    appendLine(
                        "    ${konst(name)}(\"${it["word"]}\", \"${it["shape"]}\", " +
                            "ColorToken(\"${it["color"]}\"), ColorToken(\"${it["surface"]}\")),",
                    )
                }
                appendLine("    ;")
                appendLine("}")
            },
        )
    }
}

kotlin.sourceSets.main { kotlin.srcDir(generateTokens) }
