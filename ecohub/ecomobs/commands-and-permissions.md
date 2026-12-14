---
title: "Commands and Permissions"
sidebar_position: 7
---

Every EcoMobs command and the permission that gates it. The base commands cover reloading, spawning, giving, killing, and importing or exporting mobs; the spawner commands hand out and edit spawner items and blocks. Grant the permission alongside each command you want a role to use.

## Commands

| Command                                    | Description                                          | Permission               |
|--------------------------------------------|------------------------------------------------------|--------------------------|
| `/ecomobs reload`                          | Reloads the plugin                                   | `ecomobs.command.reload` |
| `/ecomobs spawn <mob> [x] [y] [z] [world] [amount]` | Spawns the EcoMobs, optionally spawning multiple at once | `ecomobs.command.spawn`  |
| `/ecomobs give <player> <mob>`             | Give the player an EcoMob spawn egg                   | `ecomobs.command.give`   |
| `/ecomobs killall [mob]`                 | Kills every EcoMob in loaded chunks, or only the given mob type | `ecomobs.command.killall` |
| `/ecomobs schedule list [mob] [page]` | Shows each scheduled spawn point's alive count and when it spawns next, 10 per page | `ecomobs.command.schedule.list` |
| `/ecomobs schedule reset <mob> <point\|all>` | Removes the point's mobs and spawns again as soon as it can | `ecomobs.command.schedule.reset` |
| `/ecomobs import <id>`                     | Import a mob from [lrcdb](https://lrcdb.auxilor.io/) | `ecomobs.command.import` |
| `/ecomobs export <id>`                     | Export a mob to [lrcdb](https://lrcdb.auxilor.io/)   | `ecomobs.command.export` |

## Spawner Commands

| Command                                                          | Description                                                                        | Permission                          |
|------------------------------------------------------------------|------------------------------------------------------------------------------------|-------------------------------------|
| `/ecomobs spawner give <player> <mob> [amount] [attributes...]`  | Give spawner items to a player, with optional attribute customization              | `ecomobs.command.spawner.give`      |
| `/ecomobs spawner modify <attribute> [value...]`                 | Modify attributes on a held spawner item or targeted spawner block (player only)  | `ecomobs.command.spawner.modify`    |

To modify a placed spawner, look at a spawner within 5 blocks and run the modify command.

### Spawner Attributes

Both the `give` and `modify` commands accept the following attributes:

| Attribute          | Value(s)                                       | Description                                          | Modify Permission                                  |
|--------------------|------------------------------------------------|------------------------------------------------------|----------------------------------------------------|
| `mob`              | `<mobId>`                                      | The mob type the spawner spawns                      | `ecomobs.command.spawner.modify.mob`               |
| `delay`            | `<min> <max>`                                  | Spawn delay range in ticks                           | `ecomobs.command.spawner.modify.delay`             |
| `radius`           | `<value>`                                      | Spawn radius in blocks (min 1)                       | `ecomobs.command.spawner.modify.radius`            |
| `player-radius`    | `<value>`                                      | Required player proximity in blocks (min 1)          | `ecomobs.command.spawner.modify.player-radius`     |
| `count`            | `<value>`                                      | Number of entities to spawn per cycle (min 1)        | `ecomobs.command.spawner.modify.count`             |
| `max-nearby`       | `<value>`                                      | Maximum nearby entities before suppressing (min 1)   | `ecomobs.command.spawner.modify.max-nearby`        |
| `pickup`           | `allow` \| `silk_touch` \| `deny`              | How players can pick up the spawner                  | `ecomobs.command.spawner.modify.pickup`            |
| `particle`         | `none` \| `<animation_name>`                   | Particle animation displayed by the spawner          | `ecomobs.command.spawner.modify.particle`          |
| `explosion-proof`  | `true` \| `false`                              | Whether the spawner survives explosions              | `ecomobs.command.spawner.modify.explosion-proof`   |
| `no-ai`            | `true` \| `false`                             | Whether spawned mobs have their AI disabled          | `ecomobs.command.spawner.modify.no-ai`             |
| `stack-size`       | `<value>`                                      | How many spawners it stands in for (min 1, not capped by `max-size`) | `ecomobs.command.spawner.modify.stack-size`        |

Leaving out an attribute's value, or giving one that isn't valid, replies with what it takes, for example `delay needs a value! Usage: delay <min ticks> <max ticks>`. The messages are `spawner-missing-value` and `spawner-invalid-value` in your language file.

### Additional Permissions

These permissions are not tied to commands but control player interactions with spawners:

| Permission                           | Description                                                              |
|--------------------------------------|--------------------------------------------------------------------------|
| `ecomobs.spawner.pickup`             | Allows picking up spawners when the pickup mode is set to `allow`        |
| `ecomobs.spawner.pickup.silktouch`   | Allows picking up spawners with Silk Touch when pickup mode is `silk_touch` |

<hr/>

## Where to go next

- **Make a mob:** [How to Make a Custom Mob](how-to-make-a-custom-mob) to give spawn and give commands something to summon.
- **Spawners:** [Custom Spawners](custom-spawners) for what each attribute does and how spawners tick.
- **Stacking:** [Spawner Stacking](spawner-stacking) for what `stack-size` does in the world.
- **Spawner settings:** the [Plugin Config](plugin-config) reference for spawner display and animations.
- **Import mobs:** browse community configs on [lrcdb](https://lrcdb.auxilor.io/).