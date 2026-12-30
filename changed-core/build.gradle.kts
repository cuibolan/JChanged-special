plugins {
    `java-library`
}

description = "Private runtime core: mod loading pipeline, lifecycle dispatch, event bus, resource access."

dependencies {
    api(project(":changed-api"))
    api(project(":changed-platform"))
    implementation(project(":changed-loader-spi"))

    // JNA 仅用于在 Windows 上惰性对接 rpgmard C 库；非 Windows / 缺少原生库时不加载，不影响 headless 与 CI。
    implementation("net.java.dev.jna:jna:5.14.0")

    testImplementation(project(":changed-desktop"))
}
