plugins {
    kotlin("jvm") version libs.versions.kotlin.get()
    kotlin("plugin.serialization") version libs.versions.kotlin.get()
}

group = "ru.bright"

dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:${libs.versions.coroutines.get()}")
    implementation("com.google.code.gson:gson:${libs.versions.gson.get()}")
    implementation("com.squareup.okhttp3:logging-interceptor:${libs.versions.okhttpInterceptor.get()}")
    implementation("io.github.kotlin-telegram-bot.kotlin-telegram-bot:telegram:${libs.versions.telegram.get()}")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:${libs.versions.kotlinSerialization.get()}")
    implementation("ch.qos.logback:logback-classic:${libs.versions.logback.get()}")

    testImplementation("org.junit.jupiter:junit-jupiter-api:${libs.versions.junit.get()}")
    testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine:${libs.versions.junit.get()}")
    testImplementation("io.mockk:mockk:${libs.versions.mock.get()}")
    testImplementation(kotlin("test-junit5"))
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:${libs.versions.coroutinesTest.get()}")

}

tasks.test {
    useJUnitPlatform()
}
kotlin {
    jvmToolchain(17)
}

