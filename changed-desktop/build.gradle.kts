plugins {
    `java-library`
}

description = "Desktop platform backend. Headless stub today, libGDX/LWJGL backend later."

dependencies {
    api(project(":changed-platform"))
}
