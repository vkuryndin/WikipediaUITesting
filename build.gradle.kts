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

val selectedTestGroup = providers.gradleProperty("testGroup").orNull
require(selectedTestGroup == null || selectedTestGroup in listOf("smoke", "regression")) {
    "testGroup must be smoke or regression"
}

val cleanAllureResults = tasks.register<Delete>("cleanAllureResults") {
    mustRunAfter(tasks.named("clean"))
    delete(layout.buildDirectory.dir("allure-results"))
}

tasks.withType<Test>().configureEach {
    dependsOn(cleanAllureResults)
    val suite = when (name) {
        "test" -> "Web UI"
        "mobileTest" -> "Mobile UI"
        "apiTest" -> "API"
        else -> name
    }
    useTestNG {
        suiteName = "Wikipedia"
        testName = suite
        selectedTestGroup?.let { includeGroups(it) }
    }
    systemProperty("allure.results.directory",
        layout.buildDirectory.dir("allure-results").get().asFile.absolutePath)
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

// Run only web tests in the default test task.
tasks.named<Test>("test") {
    maxParallelForks = providers.gradleProperty("webForks").map { value ->
        val forks = value.toIntOrNull()
            ?: throw GradleException("webForks must be an integer between 1 and 3")
        require(forks in 1..3) { "webForks must be between 1 and 3" }
        forks
    }.getOrElse(1)
    exclude("**/tests/mobile/**")
    exclude("**/tests/api/**")
    outputs.upToDateWhen { false }
}

tasks.register<Test>("mobileTest") {
    group = "verification"
    description = "Run Wikipedia Android UI tests via Appium"
    testClassesDirs = sourceSets["test"].output.classesDirs
    classpath = sourceSets["test"].runtimeClasspath
    include("**/tests/mobile/**/*Test.class")
    maxParallelForks = 1
    testLogging {
        showStandardStreams = true
    }
    // Live UI tests must run again even if their source code is unchanged.
    outputs.upToDateWhen { false }
}

tasks.register<Test>("apiTest") {
    group = "verification"
    description = "Run Wikipedia Action API tests via REST Assured"
    testClassesDirs = sourceSets["test"].output.classesDirs
    classpath = sourceSets["test"].runtimeClasspath
    include("**/tests/api/**/*Test.class")
    maxParallelForks = 1
    outputs.upToDateWhen { false }
}
