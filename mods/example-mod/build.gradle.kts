plugins {
    `java-library`
}

description = "Example mod: demonstrates the mod-facing API only (no changed-core on the compile classpath)."

dependencies {
    implementation(project(":changed-api"))
}
