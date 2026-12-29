plugins {
    `java-library`
}

description = "Desktop platform backends: headless stub for CI and libGDX (LWJGL3) windowed backend."

dependencies {
    api(project(":changed-platform"))
    api("com.badlogicgames.gdx:gdx:1.12.1")
    api("com.badlogicgames.gdx:gdx-backend-lwjgl3:1.12.1")
    runtimeOnly("com.badlogicgames.gdx:gdx-platform:1.12.1:natives-desktop")
}
