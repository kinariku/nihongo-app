pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "NihongoApp"
include(":app", ":mawaru-ui")
// まわるUIキットの部品ライブラリ（リポジトリ直下の submodule mawaru-ui-kit/）
project(":mawaru-ui").projectDir = file("../mawaru-ui-kit/android/mawaru-ui")
