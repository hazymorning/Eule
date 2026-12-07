// The check fetches what Maven Central holds from Google's mirror of it. Maven Central answers shared CI runners with
// 429 Too Many Requests, and a run on a new branch starts without a cache: it fetches every dependency afresh, and
// Robolectric its Android runtime of about 400 MB. Maven Central stays behind the mirror for what the mirror lacks yet.
val mirror = "https://maven-central.storage-download.googleapis.com/maven2/"

fun RepositoryHandler.mirrored() =
    withType<MavenArtifactRepository>().configureEach {
        if (url.host == "repo.maven.apache.org") setUrl(mirror)
    }

beforeSettings {
    pluginManagement.repositories.mirrored()
    dependencyResolutionManagement.repositories.mirrored()
}

// Maven Central by its other name, which the mirror does not replace, last.
settingsEvaluated {
    pluginManagement.repositories.maven("https://repo1.maven.org/maven2/")
    dependencyResolutionManagement.repositories.maven("https://repo1.maven.org/maven2/")
}

allprojects {
    tasks.withType<Test>().configureEach { systemProperty("robolectric.dependency.repo.url", mirror) }
}
