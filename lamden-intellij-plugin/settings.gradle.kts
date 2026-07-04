import org.jetbrains.intellij.platform.gradle.extensions.intellijPlatform

rootProject.name = "lamden-intellij-plugin"

pluginManagement {
    plugins {
        id("org.jetbrains.kotlin.jvm") version "2.1.20"
    }
}

plugins {
    id("org.jetbrains.intellij.platform.settings") version "2.17.0"
}

@Suppress("UnstableApiUsage")
dependencyResolutionManagement {
    repositories {
        mavenCentral()
        // The main Lamden project is a plain Maven build; it is installed into the local
        // Maven repository (`mvn install` in the repo root) so this Gradle project can depend
        // on its compiled ANTLR Lexer/Parser classes instead of duplicating the grammar.
        mavenLocal()

        intellijPlatform {
            defaultRepositories()
        }
    }
}
