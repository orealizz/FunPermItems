plugins { kotlin("jvm") version "2.5.0" }
group = "su.funtime"
version = "1.0.0"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

kotlin {
    jvmToolchain(25)
    sourceSets.main { kotlin.srcDir("src/main/java") }
}

val library = files(providers.gradleProperty("funLibraryJar")
    .orElse("../D/Project/aeth_jopa/FunLibrary/target/FunLibrary-1.0-SNAPSHOT.jar"))
dependencies {
    compileOnly("io.papermc.paper:paper-api:26.3.build.273-stable")
    compileOnly("net.luckperms:api:5.4")
    compileOnly(library)
    compileOnly(files(providers.gradleProperty("guiJar").orElse("../D/Project/aeth_jopa/AdrenalinGUI/target/AdrenalinGUI-1.0-SNAPSHOT.jar")))
    compileOnly(files(providers.gradleProperty("funItemsJar").orElse("../FunItems/build/libs/FunItems-1.0.0.jar")))
    testImplementation(library)
    testImplementation(kotlin("test-junit5"))
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testRuntimeOnly("org.slf4j:slf4j-api:2.0.17")
}
tasks.test { useJUnitPlatform() }
tasks.processResources { filesMatching("plugin.yml") { expand("version" to project.version) } }
