# Test server (Fabric)

Local Fabric server for testing the Civilizations mod outside the dev environment.

| Part | Version | Source |
|------|---------|--------|
| Minecraft | 26.2 | downloaded by the launcher from Mojang on first run |
| Fabric loader | 0.20.1 | `fabric-server-launch.jar` (installer 1.1.2), meta.fabricmc.net |
| Fabric API | 0.161.1+26.2 | `mods/`, Modrinth, sha512 verified |
| owo-lib | 0.13.1+26.2 | `mods/`, Modrinth, sha512 verified |
| Java | Temurin 25.0.5.1+2 | `../.tools/jdk-25.0.5.1+2`, Adoptium, sha256 verified |

Why 26.2 and not 26.3: owo-lib has no 26.3 release yet (checked 2026-12-06). Move up when it ships.

The system Java on this machine is 21, which is too old for Minecraft 26.x, so use the bundled Java 25 below.

## First run

From this folder:

```powershell
& "..\.tools\jdk-25.0.5.1+2\bin\java.exe" -Xmx2G -jar fabric-server-launch.jar nogui
```

The first run downloads the vanilla server and stops at the EULA. Read https://aka.ms/MinecraftEULA, set `eula=true` in `eula.txt`, and run the same command again.
