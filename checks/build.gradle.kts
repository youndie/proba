plugins {
    alias(wip.plugins.kotlinJvm)
    application
    id("io.github.youndie.sborka.jvm")
    id("io.github.youndie.sborka.lint")
    // Mutation testing (kaputt, through sborka): nothing is instrumented until `mutationTest` is
    // named; then the lines changed since origin/main are. docs/README.md, «Mutation testing».
    id("io.github.youndie.sborka.mutation")
}

dependencies {
    api(project(":reader"))
    implementation(libs.ktor.client.cio)

    testImplementation(kotlin("test"))
    testImplementation(libs.ktor.client.mock)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(testFixtures(project(":reader")))
}

application { mainClass.set("dev.youndie.proba.checks.MainKt") }

// The run reports its own outcome; letting Gradle bury it under a stack trace defeats the point.
tasks.named<JavaExec>("run") { isIgnoreExitValue = true }

sourceSets.test { resources.srcDir(rootProject.file("fixtures")) }
