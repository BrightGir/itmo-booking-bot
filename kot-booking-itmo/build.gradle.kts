plugins {
    kotlin("jvm") version libs.versions.kotlin.get()
    kotlin("plugin.serialization") version libs.versions.kotlin.get()
    id("com.gradleup.shadow") version "8.3.1"
}

group = "ru.bright"
version = "1.0-SNAPSHOT"

tasks.shadowJar {
    archiveClassifier.set("")
    manifest {
        attributes["Main-Class"] = "ru.bright.MainKt"
    }
}
dependencies {
    testImplementation(kotlin("test"))
    testImplementation("io.ktor:ktor-client-mock:${libs.versions.ktor.get()}")
    testImplementation("io.mockk:mockk:1.13.8")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.1")
    implementation(project(":kot-booking-core"))
    implementation("io.github.cdimascio:dotenv-kotlin:${libs.versions.dotenvKotlin.get()}")
    implementation("com.zaxxer:HikariCP:${libs.versions.hikariCP.get()}")

    compileOnly("io.github.kotlin-telegram-bot.kotlin-telegram-bot:telegram:${libs.versions.telegram.get()}")

    implementation("org.xerial:sqlite-jdbc:${libs.versions.sqlite.get()}")
    implementation("ch.qos.logback:logback-classic:${libs.versions.logback.get()}")
    implementation("org.jsoup:jsoup:${libs.versions.jsoup.get()}")
    implementation("io.ktor:ktor-client-core:${libs.versions.ktor.get()}")
    implementation("io.ktor:ktor-client-cio:${libs.versions.ktor.get()}")
    implementation("io.ktor:ktor-client-content-negotiation:${libs.versions.ktor.get()}")
    implementation("io.ktor:ktor-serialization-kotlinx-json:${libs.versions.ktor.get()}")

    implementation("org.jetbrains.exposed:exposed-core:${libs.versions.exposed.get()}")
    implementation("org.jetbrains.exposed:exposed-dao:${libs.versions.exposed.get()}")
    implementation("org.jetbrains.exposed:exposed-jdbc:${libs.versions.exposed.get()}")
    implementation("org.jetbrains.exposed:exposed-java-time:${libs.versions.exposed.get()}")
}

tasks.test {
    useJUnitPlatform()
}
kotlin {
    jvmToolchain(17)
}