plugins {
    kotlin("jvm")
    kotlin("plugin.serialization")
    application
}

group = "com.tasp.relay"
version = "0.1.0"

dependencies {
    // Ktor server core + Netty engine (verified 3.2.0 stable)
    implementation("io.ktor:ktor-server-core:3.6.1")
    implementation("io.ktor:ktor-server-netty:3.6.1")
    implementation("io.ktor:ktor-server-content-negotiation:3.6.1")
    implementation("io.ktor:ktor-serialization-kotlinx-json:3.6.1")
    implementation("io.ktor:ktor-server-call-logging:3.6.1")
    implementation("io.ktor:ktor-server-status-pages:3.6.1")
    implementation("io.ktor:ktor-server-rate-limit:3.6.1")

    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")
    implementation("ch.qos.logback:logback-classic:1.5.18")

    testImplementation(kotlin("test"))
    testImplementation("io.ktor:ktor-server-test-host:3.6.1")
}

kotlin {
    jvmToolchain(21)
}

application {
    mainClass.set("com.tasp.relay.MainKt")
}

tasks.test {
    useJUnitPlatform()
}

// Self-contained fat jar for deployment
tasks.register<Jar>("fatJar") {
    archiveBaseName.set("tasp-relay-server")
    archiveClassifier.set("all")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    manifest {
        attributes["Main-Class"] = "com.tasp.relay.MainKt"
    }
    from(sourceSets.main.get().output)
    dependsOn(configurations.runtimeClasspath)
    from({
        configurations.runtimeClasspath.get().filter { it.name.endsWith("jar") }.map { zipTree(it) }
    })
}
