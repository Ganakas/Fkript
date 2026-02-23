![Skript Language](.github/assets/Cover.jpg)

---

# Fkript — Skript for Folia

> **This is a Folia-compatible fork of [SkriptLang/Skript](https://github.com/SkriptLang/Skript) 2.14.1.**  
> Original project and all credits belong to the Skript team. Licensed under GPL-3.0.

## What is Fkript?

Fkript is a port of Skript 2.14.1 to [Folia](https://github.com/PaperMC/Folia) — PaperMC's fork that uses a thread-per-region model.  
Vanilla Skript crashes on Folia because it calls Bukkit API from wrong threads. This fork fixes that.

## Download

Grab the latest JAR from the [releases page](https://github.com/Ganakas/Fkript/releases).  
Drop `Fkript-*.jar` into your Folia server's `plugins/` folder.

## What was changed

| File | Fix |
|------|-----|
| `FoliaScheduler.java` | Correct scheduler routing — entity/region/global |
| `EffCommand.java` | Player commands via `CommandMap.dispatch()` on entity scheduler |
| `ExprTime.java` | `setTime()` wrapped in global scheduler |
| `WeatherType.java` | `setWeather()` wrapped in global scheduler |
| `EffIgnite.java` | Region ownership check + `runForEntity` fallback |
| `EffKill.java` | Region ownership check + `runForEntity` fallback |
| `Skript.java` | Folia-aware `dispatchCommand()` using `CommandMap` |

## Testing

Tested on **Folia 1.21.8** with 23 automated Skript tests covering:  
commands, events, variables, loops, functions, scheduling, entity manipulation,  
block manipulation, teleportation, visual effects, and more — all passing.

## Compatibility

- **Folia 1.21.x** ✅
- **Paper** — should still work (schedulers fall back gracefully)
- **Skript addons** — may or may not work depending on their own thread-safety

## How to build

Requires Java 21+.

```bash
# Windows
gradlew clean build -x test -x checkstyleMain -x checkstyleTest

# Linux/Mac
./gradlew clean build -x test -x checkstyleMain -x checkstyleTest
```

## Reporting Issues

Please open an issue on this repository. Issues related to the original Skript (not Folia threading) should be reported to [SkriptLang/Skript](https://github.com/SkriptLang/Skript/issues).

---

# About Skript (original)

Skript is a Minecraft scripting plugin that lets server owners modify their server without writing Java.  
Full documentation is available at [docs.skriptlang.org](https://docs.skriptlang.org/).

## Relevant Links

- [skUnity forums](https://forums.skunity.com)
- [skUnity addon releases](https://forums.skunity.com/forums/addon-releases)
- [Skript Hub](https://skripthub.net)

## Developers

All code is owned by its writer, licensed under GPLv3 (see [LICENSE](LICENSE)).  
Some contributors may choose to release their code under the MIT License.  
Further information can be found within [LICENSING.md](LICENSING.md).

Contributors to the original project: [SkriptLang/Skript contributors](https://github.com/SkriptLang/Skript/graphs/contributors).
