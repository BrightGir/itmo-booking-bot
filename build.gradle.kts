plugins {
    kotlin("jvm") version "1.9.25"
}

group = "ru.bright"
version = "1.0-SNAPSHOT"

repositories {

}

dependencies {
    testImplementation(kotlin("test"))
}


tasks.test {
    useJUnitPlatform()
}
kotlin {
    jvmToolchain(17)
}