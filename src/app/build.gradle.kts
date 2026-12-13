import org.gradle.api.plugins.quality.Checkstyle
import org.gradle.api.plugins.quality.Pmd

plugins {
    id("com.android.application")
    checkstyle
    pmd
}

android {
    namespace = "net.micode.notes"
    compileSdk = 36

    defaultConfig {
        applicationId = "net.micode.notes"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    useLibrary("org.apache.http.legacy")

    lint {
        abortOnError = false
    }
}

checkstyle {
    toolVersion = "10.21.2"
    configFile = rootProject.file("config/checkstyle/checkstyle.xml")
}

pmd {
    toolVersion = "7.9.0"
    ruleSets = listOf()
    ruleSetFiles = files(rootProject.file("config/pmd/ruleset.xml"))
}

val maintainedJavaSources = fileTree("src/main/java") {
    include("net/micode/notes/ai/**/*.java")
    include("net/micode/notes/feature/**/*.java")
}

tasks.register<Checkstyle>("checkstyleMaintained") {
    group = "verification"
    description = "Run Checkstyle on newly added and maintained feature packages"
    source = maintainedJavaSources
    classpath = files()
    ignoreFailures = false
    reports {
        xml.required.set(true)
        html.required.set(true)
        xml.outputLocation.set(layout.buildDirectory.file("reports/checkstyle/maintained.xml"))
        html.outputLocation.set(layout.buildDirectory.file("reports/checkstyle/maintained.html"))
    }
}

tasks.register<Pmd>("pmdMaintained") {
    group = "verification"
    description = "Run PMD on newly added and maintained feature packages"
    source = maintainedJavaSources
    ignoreFailures = false
    reports {
        xml.required.set(true)
        html.required.set(true)
        xml.outputLocation.set(layout.buildDirectory.file("reports/pmd/maintained.xml"))
        html.outputLocation.set(layout.buildDirectory.file("reports/pmd/maintained.html"))
    }
}

tasks.register<Checkstyle>("checkstyleAll") {
    group = "verification"
    description = "Run Checkstyle on all main Java sources (informational)"
    source = fileTree("src/main/java") { include("**/*.java") }
    classpath = files()
    ignoreFailures = true
    reports {
        xml.required.set(true)
        html.required.set(true)
        xml.outputLocation.set(layout.buildDirectory.file("reports/checkstyle/all.xml"))
        html.outputLocation.set(layout.buildDirectory.file("reports/checkstyle/all.html"))
    }
}

tasks.register<Pmd>("pmdAll") {
    group = "verification"
    description = "Run PMD on all main Java sources (informational)"
    source = fileTree("src/main/java") { include("**/*.java") }
    ignoreFailures = true
    reports {
        xml.required.set(true)
        html.required.set(true)
        xml.outputLocation.set(layout.buildDirectory.file("reports/pmd/all.xml"))
        html.outputLocation.set(layout.buildDirectory.file("reports/pmd/all.html"))
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
