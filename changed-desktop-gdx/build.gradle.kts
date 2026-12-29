plugins {
    `java-library`
}

description = "libGDX (LWJGL3) desktop backend implementing the platform SPI; placeholder visuals only."

dependencies {
    api(project(":changed-platform"))
    implementation(project(":changed-desktop"))
    api("com.badlogicgames.gdx:gdx:1.12.1")
    api("com.badlogicgames.gdx:gdx-backend-lwjgl3:1.12.1")
    runtimeOnly("com.badlogicgames.gdx:gdx-platform:1.12.1:natives-desktop")
}
