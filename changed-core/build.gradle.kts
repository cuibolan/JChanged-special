plugins {
    `java-library`
}

description = "Private runtime core: mod loading pipeline, lifecycle dispatch, event bus, resource access."

dependencies {
    api(project(":changed-api"))
    api(project(":changed-platform"))
    implementation(project(":changed-loader-spi"))

    testImplementation(project(":changed-desktop"))
}
