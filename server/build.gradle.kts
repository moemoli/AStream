plugins {
    id("io.ktor.plugin")
    kotlin("jvm")
}

group = "moe.imoli.astream"
version = "0.0.1"

dependencies {
    implementation("io.ktor:ktor-server-cio")
    implementation("io.ktor:ktor-server-cors")
}

kotlin {
    jvmToolchain(21)
}