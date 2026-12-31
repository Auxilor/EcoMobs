<div align="center">

# EcoMobs

**Custom mobs, bosses and spawners from config files.**

[![Version](https://img.shields.io/github/v/tag/Auxilor/EcoMobs?sort=semver&style=for-the-badge&label=version&color=2ea44f)](https://ecohub.wiki/resources/ecomobs)
[![Build](https://img.shields.io/github/actions/workflow/status/Auxilor/EcoMobs/build.yml?branch=master&style=for-the-badge&label=build)](https://github.com/Auxilor/EcoMobs/actions/workflows/build.yml)
[![Servers](https://img.shields.io/bstats/servers/20581?style=for-the-badge&color=informational)](https://bstats.org/plugin/bukkit/EcoMobs/20581)
[![Players](https://img.shields.io/bstats/players/20581?style=for-the-badge&color=informational)](https://bstats.org/plugin/bukkit/EcoMobs/20581)
[![Discord](https://img.shields.io/discord/452518336627081236?style=for-the-badge&label=discord&color=5865F2)](https://discord.gg/ZcwpSsE)

![Minecraft 1.21+](https://img.shields.io/badge/Minecraft-1.21+-62B47A?style=flat-square)
![Spigot, Paper and Folia](https://img.shields.io/badge/Spigot%20%7C%20Paper%20%7C%20Folia-supported-F7CF0D?style=flat-square)
[![License](https://img.shields.io/badge/license-GPLv3-lightgrey?style=flat-square)](LICENSE.md)

[Buy](#buy) · [Documentation](https://ecohub.wiki/wiki/ecomobs) · [Features](#features) · [Build](#build) · [Discord](https://ecohub.wiki/discord) · [Donate](https://ecohub.wiki/donate)

</div>

---

## Features

- **Any mob.** Set its base type, stats, equipment, drops, effects and boss bar in one YAML file.
- **Bosses with phases.** Split a fight into stages drained by damage, hits or anything you can count.
- **Your own spawning.** Replace vanilla mobs, use conditions, or hand out spawn eggs and totems.
- **Custom spawners.** For any mob, with their own pickup rules, explosion immunity and particles.
- **Stacking.** Mob and spawner stacking keep big farms down to a few entities.
- **Custom models.** Works with ModelEngine and BetterModel.

## Buy

| | |
| --- | --- |
| **EcoMobs** | [EcoHub](https://ecohub.wiki/resources/ecomobs), [SpigotMC](https://www.spigotmc.org/resources/86576/), [BuiltByBit](https://builtbybit.com/resources/23936/) or [VoxelShop](https://polymart.org/resource/525) |
| **Requires** | [eco](https://ecohub.wiki/resources/eco) 2027.01 or newer |
| **Minecraft** | 1.21 or newer |
| **Server** | Paper (recommended), Spigot or Folia |

Put EcoMobs and eco in `plugins/` and restart.

> [!IMPORTANT]
> **Coming from a version before 2027.01?** Back up your server and database, then update eco and all of your eco plugins
> together. Old and new versions do not work with each other. The [eco README](https://github.com/Auxilor/eco#download) has the
> details.

## Documentation

The [wiki](https://ecohub.wiki/wiki/ecomobs) covers everything. Good places to start:

- [How to Make a Custom Mob](ecohub/ecomobs/how-to-make-a-custom-mob.md)
- [How to Make Mob Categories](ecohub/ecomobs/how-to-make-mob-categories.md)
- [Custom Spawners](ecohub/ecomobs/custom-spawners.md)
- [Mob Stacking](ecohub/ecomobs/mob-stacking.md)
- [Spawner Stacking](ecohub/ecomobs/spawner-stacking.md)
- [Mob Behaviour](ecohub/ecomobs/mob-behaviour.md)
- [Commands and Permissions](ecohub/ecomobs/commands-and-permissions.md)
- [Plugin Config](ecohub/ecomobs/plugin-config.md)

## Build

You need Java 25 or newer to run Gradle.

```bash
git clone https://github.com/Auxilor/EcoMobs
cd EcoMobs
./gradlew build
```

### API

`build.gradle.kts`

```kotlin
repositories {
    maven("https://ecohub.wiki/maven/api/")
}

dependencies {
    compileOnly("wiki.ecohub:EcoMobs:2027.01")
}
```

Questions are welcome in the [Discord](https://ecohub.wiki/discord).

## License

EcoMobs is licensed under the [GNU GPLv3](LICENSE.md).

---

<div align="center">

### Our hosting partner

<a href="https://bearded.wtf/eco"><img src="https://ecohub.wiki/api/public/media/beardedhost-wide" alt="BeardedHost"></a>

</div>
