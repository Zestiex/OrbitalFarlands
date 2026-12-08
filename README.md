# OrbitalFarlands

Dedicated server-side Fabric mod template for **Minecraft 26.3**.

## Java 25 Setup

This project targets and enforces **Java 25**:
- **Gradle Java Toolchain** (`build.gradle` + `settings.gradle`): configured with `JavaLanguageVersion.of(25)` and `org.gradle.toolchains.foojay-resolver-convention` (`1.0.0`) so Gradle automatically detects or provisions a Java 25 JDK.
- **Gradle Daemon JVM** (`gradle/gradle-daemon-jvm.properties`): pins the Gradle daemon runtime to Java 25.
- **Version file** (`.java-version`): set to `25` for version managers and IDEs.

## Toolchain Versions

- Java: `25`
- Gradle Wrapper: `9.8.2` (`./gradlew` / `gradlew.bat`)
- Minecraft: `26.3` (unobfuscated)
- Fabric Loom: `1.19-SNAPSHOT` (`net.fabricmc.fabric-loom` with `serverOnlyMinecraftJar()`)
- Fabric Loader: `0.20.1`
- Fabric API: `0.169.0+26.3`

## Common Commands

Build the mod JAR (outputs to `build/libs/`):

```powershell
.\gradlew.bat build
```

Launch a local Fabric dedicated test server:

```powershell
.\gradlew.bat runServer
```
