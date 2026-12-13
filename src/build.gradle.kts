plugins {
    id("com.android.application") version "9.1.0" apply false
}

subprojects {
    if (projectDir.absolutePath.any { it.code > 127 }) {
        layout.buildDirectory.set(
            file("${System.getProperty("java.io.tmpdir")}/xiaomi-notes-build/${name}")
        )
    }
}
