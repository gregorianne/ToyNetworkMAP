plugins {
    java
    application
    id("org.openjfx.javafxplugin") version "0.1.0"
}

group = "org.example"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(27)
    }
}

application {
    mainModule.set("toynetwork")
    mainClass.set("app.StartApplication")
}

javafx {
    version = "27"
    modules = listOf("javafx.controls", "javafx.fxml")
}

dependencies {
    testImplementation(platform("org.junit:junit-bom:6.0.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation("org.mockito:mockito-core:5.14.2")
    implementation("org.postgresql:postgresql:42.7.14")
}

// the tests run on the classpath, so module-info.java does not have to require JUnit and Mockito
tasks.named<JavaCompile>("compileTestJava") {
    modularity.inferModulePath.set(false)
}

tasks.test {
    useJUnitPlatform()
    modularity.inferModulePath.set(false)
    // lets Mockito (Byte Buddy) create mocks on a JDK newer than the one it was released for
    jvmArgs("-Dnet.bytebuddy.experimental=true", "-XX:+EnableDynamicAgentLoading")
    // prints every test in the console, not only the failed ones
    testLogging {
        events("passed", "failed", "skipped")
    }
}