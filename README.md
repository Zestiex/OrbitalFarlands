# OrbitalFarlands

Dedicated server-side Fabric mod template for **Minecraft 26.3**.

## Requirements

- **Java 25** (JDK 25 is required to build and run Minecraft 26.3 mods)
- Gradle wrapper is included (`./gradlew` / `gradlew.bat`, Gradle 9.8.2)

## Toolchain Versions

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
