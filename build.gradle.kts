plugins {
    java
}

group = "it.warpnest"
version = "1.2.0"

// Versione esatta della Paper API usata per compilare
// e versione API dichiarata nel plugin.yml (es. 26.4).
val paperVersion = providers.gradleProperty("paperVersion").get()
val apiVersion = providers.gradleProperty("apiVersion").get()

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    // compileOnly: la Paper API è già presente nel server, non va nel JAR.
    compileOnly("io.papermc.paper:paper-api:$paperVersion")
}

java {
    // Paper 26.x richiede Java 25.
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

tasks.processResources {
    inputs.property("apiVersion", apiVersion)
    filesMatching("plugin.yml") {
        expand("apiVersion" to apiVersion)
    }
}
