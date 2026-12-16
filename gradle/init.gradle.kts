// Redirect Maven Central to Google's mirror in CI to avoid 429 rate limits.
// Only applies when CI environment variable is set (GitHub Actions sets CI=true).
if (System.getenv("CI") == "true") {
    val mirror = "https://maven-central.storage-download.googleapis.com/maven2/"

    fun RepositoryHandler.redirectCentral() {
        all {
            if (this is MavenArtifactRepository) {
                val host = url.host
                if (host == "repo.maven.apache.org" || host == "repo1.maven.org") {
                    setUrl(mirror)
                }
            }
        }
    }

    settingsEvaluated {
        pluginManagement.repositories.redirectCentral()
        dependencyResolutionManagement.repositories.redirectCentral()
    }
}
