plugins {
    application
}

description = "Host shell: entry point, game loop and mod/mod loading wiring."

dependencies {
    implementation(project(":changed-core"))
    implementation(project(":changed-platform"))
    implementation(project(":changed-api"))
    implementation(project(":changed-loader-spi"))
    implementation(project(":changed-desktop"))
    implementation(project(":changed-desktop-gdx"))
}

application {
    mainClass = "com.changedspecial.game.ChangedGameMain"
}

// 把示例模组放进运行时的 mods/ 目录，`gradlew :changed-game:installMods` 之后即可加载。
tasks.register<Copy>("installMods") {
    from(project(":mods:example-mod").tasks.named("jar"))
    into(layout.buildDirectory.dir("mods"))
}
