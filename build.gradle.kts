plugins {
    id("java")
}

group = "org.wikipedia.testing"
version = "1.0.0-SNAPSHOT"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(17))
    }
}

repositories {
    mavenCentral()
}

dependencies {
    // Test framework
    testImplementation("org.testng:testng:7.12.0")

    // Web testing
    testImplementation(enforcedPlatform("org.seleniumhq.selenium:selenium-bom:4.55.0"))
    testImplementation("org.seleniumhq.selenium:selenium-java")

    // Mobile testing
    testImplementation("io.appium:java-client:11.1.0")

    // API testing
    testImplementation("io.rest-assured:rest-assured:7.0.0")
    testImplementation("io.rest-assured:json-path-gpath:7.0.0")

    // Reporting
    testImplementation("io.qameta.allure:allure-testng:3.2.0")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

tasks.withType<Test>().configureEach {
    useTestNG()
    System.getProperties().forEach { key, value ->
        if (key.toString().startsWith("web.") ||
            key.toString().startsWith("mobile.") ||
            key.toString().startsWith("api.")
        ) {
            systemProperty(key.toString(), value)
        }
    }

    testLogging {
        events("passed", "failed", "skipped")
        showExceptions = true
        showCauses = true
        showStackTraces = true
    }
}
