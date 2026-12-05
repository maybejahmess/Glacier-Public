param(
    [string]$Version = "dev"
)

.\gradlew clean build -Pmod_version=$Version
