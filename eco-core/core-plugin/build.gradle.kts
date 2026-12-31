import wiki.ecohub.gradle.modules.EcoModulesExtension

apply(plugin = "wiki.ecohub.eco-modules")

group = "wiki.ecohub"
version = rootProject.version

dependencies {
    api(project(":eco-core:core-api"))

    compileOnly("io.papermc.paper:paper-api:26.3.build.278-stable")
    compileOnly("io.github.arcaneplugins:levelledmobs-plugin:4.0.3.1") { isTransitive = false }
    compileOnly("me.libraryaddict.disguises:libsdisguises:26.12.15")
    compileOnly("net.coreprotect:coreprotect:25.0")

    testImplementation("org.junit.jupiter:junit-jupiter:6.1.3")
    testImplementation("io.mockk:mockk:1.14.13")
    testRuntimeOnly("net.kyori:adventure-platform-bukkit:4.4.1")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:6.1.3")
}

configure<EcoModulesExtension> {
    use("recipe", "effects-system", "custom-models", "particles")
}

configurations.testImplementation.get().extendsFrom(configurations.compileOnly.get())

tasks {
    test {
        useJUnitPlatform()
    }
}
