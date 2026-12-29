plugins {
    `java-library`
}

description = "Loader service-provider interfaces used by the runtime to discover and instantiate mods."

dependencies {
    api(project(":changed-api"))
}
