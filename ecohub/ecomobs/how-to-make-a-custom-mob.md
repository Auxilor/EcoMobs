---
title: "How to Make a Custom Mob"
sidebar_position: 1
---

A custom mob is a vanilla **base entity** wrapped with your own **stats, equipment, effects, drops, and spawning**, all defined in one config file. EcoMobs reads each file in the `mobs/` folder and registers a mob you can spawn, drop loot from, and hook effects onto. This page covers making one from scratch.

## Quick start

1. Open `plugins/EcoMobs/mobs/` and copy `_example.yml`, renaming it to your mob's ID, e.g. `necrotic_soldier.yml`. The file name (without `.yml`) is the mob ID.
2. Set the base `mob` and stat modifiers, and pick a `category` (this controls natural spawning; leave it out if the mob should never spawn naturally).
3. Set the `display-name`, then fill in the parts you want: `equipment`, `effects`, `drops`, `boss-bar`, and `spawn`.
4. Run `/ecomobs reload` to load the mob.
5. Run `/ecomobs spawn necrotic_soldier` and confirm the mob appears in the world with the name and stats you set.

:::tip
`_example.yml` is included as a reference and is **never loaded**, so copy or rename it to make a real mob. You can also organise mobs into subfolders inside `mobs/`, and they'll still load.
:::

## Naming and IDs

The mob's file name without `.yml` is its ID. This is what you pass to commands, effects, the [Entity Lookup System](https://plugins.auxilor.io/the-entity-lookup-system), and the [Item Lookup System](https://plugins.auxilor.io/the-item-lookup-system).

:::warning ID rules
IDs may only contain lowercase letters, numbers, and underscores (a-z, 0-9, _). No spaces, capitals, or hyphens, or the mob will not load.
:::

## The structure of a mob

A mob config is a set of named parts, each controlling one aspect of the mob.

| Part | What it controls |
| --- | --- |
| **Mob info** | The base entity, stat modifiers, category, display name, and lifespan |
| **Equipment** | The items the mob wears in each slot |
| **Integrations** | Hooks into other plugins (LevelledMobs, ModelEngine, etc.) |
| **Custom AI** | The mob's targeting and behaviour goals |
| **Effects** | Effects and conditions that fire on mob actions |
| **Damage stages** | Optional phases the fight moves through, drained by damage, by hits, or by anything you can count |
| **Defence** | Mounting and per-cause damage modifiers |
| **Drops** | Experience and item drops on death |
| **Boss bar** | The on-screen health bar |
| **Spawn** | Spawn totems, craftable spawn eggs, and scheduled spawning at fixed points |

Here is a complete mob with every part in place:

```yaml
# === Mob info: the base entity and identity ===
mob: zombie attack-damage:90 speed:0.345 follow-range:16 health:1000 # Base entity plus stat modifiers. See the Entity Lookup System.
category: common # The category ID. Controls natural spawning. Optional.
display-name: "&cNecrotic Soldier &7| &c%health%♥ &7| &e%time%" # Supports the internal placeholders below.
lifespan: 120 # Seconds before the mob despawns. Set to -1 to disable.

# === Damage stages: optional, splits the fight into phases ===
damage-stages:
  1:
    mode: health # This stage absorbs damage.
    health: 600 # The damage it absorbs before it ends.
    start-effects: [ ] # Effects run when the stage begins.
    end-effects: [ ] # Effects run when the stage ends.
  2:
    mode: hits # This stage takes a fixed number of hits, whatever the weapon.
    required-hits: 20 # The hits it takes before it ends.
    player-only: true # If false, fire, lava, and other mobs also cost hits.
    start-effects: [ ]
    end-effects: [ ]
  3:
    mode: trigger # This stage is drained by anything you can count, not by damage.
    required-count: 30 # The count it takes before it ends.
    radius: 32 # How far from the mob a player has to be for their count to land.
    count-methods: # What counts. The same counters EcoJobs and EcoSkills use.
      - trigger: mine_block
        value: 1
        filters:
          blocks:
            - coal_ore
    start-effects: [ ]
    end-effects: [ ]

# === Equipment: what the mob wears ===
equipment:
  hand: diamond_sword sharpness:2 # Remove any slots you don't want to fill.
  off-hand: shield
  head: ""
  chest: ""
  legs: ""
  feet: ""

# === Integrations: hooks into other plugins ===
integrations:
  levelled-mobs:
    can-level: true # Allow LevelledMobs to level this mob.
  model-engine:
    id: "" # ModelEngine model ID. Leave blank for none.
    animations: # Optional. Each takes one name or a list, picked at random each time.
      idle: [ ] # Loops while the mob stands still.
      move: [ ] # Loops while the mob moves.
      spawn: [ ] # Plays once when the mob spawns.
      melee-attack: [ ] # Plays once when the mob hits something in melee.
      ranged-attack: [ ] # Plays once when the mob shoots a projectile.
      take-damage: [ ] # Plays once when the mob is hurt.
      death: [ ] # Plays once when the mob dies.
  better-model:
    id: "" # BetterModel model ID. Leave blank for none.
    animations: # Optional. Each takes one name or a list, picked at random each time.
      idle: [ ] # Loops while the mob stands still.
      move: [ ] # Loops while the mob moves.
      spawn: [ ] # Plays once when the mob spawns.
      melee-attack: [ ] # Plays once when the mob hits something in melee.
      ranged-attack: [ ] # Plays once when the mob shoots a projectile.
      take-damage: [ ] # Plays once when the mob is hurt.
      death: [ ] # Plays once when the mob dies.
  libs-disguises:
    id: "" # LibsDisguises disguise ID. Leave blank for none.

# === Custom AI: how the mob behaves ===
custom-ai:
  clear: false # If true, custom AI replaces the vanilla entity AI.
  target-goals: [ ] # How the mob decides who to attack.
  entity-goals: [ ] # How the mob moves and behaves.

# === Effects: actions that fire on mob triggers ===
effects:
  permanent-effects: [ ] # Always active. Run as the entity.
  spawn: [ ] # On spawn. Run as the entity.
  despawn: [ ] # On despawn. Run as the entity.
  interact: [ ] # On player interact. Run as the player.
  melee-attack: [ ] # On player melee attack. Run as the player.
  ranged-attack: [ ] # On player ranged attack. Run as the player.
  any-attack: [ ] # On any player attack. Run as the player.
  take-damage: [ ] # When the mob takes damage. Run as the entity.
  damage-player: [ ] # When the mob damages a player. Run as the player.
  kill-player: [ ] # When the mob kills a player. Run as the player.
  death: [ ] # When the mob dies. Run as the entity.
  kill: [ ] # When a player kills the mob. Run as the player.

# === Defence: incoming damage handling ===
defence:
  can-mount: true # If the mob can enter boats, minecarts, etc.
  damage-modifiers: # Multiply incoming damage by cause.
    hot_floor: 1
    fire_tick: 1
    lava: 1
    suffocation: 1
    drowning: 1
    entity_explosion: 1
    block_explosion: 1

# === Drops: rewards on death ===
drops:
  experience: 30 # Experience dropped on death.
  items:
    - chance: 100 # Percent chance for this group to drop.
      items:
        - diamond_sword unbreaking:1 name:"Example Sword"

# === Boss bar: on-screen health bar ===
boss-bar:
  enabled: true # If the mob shows a boss bar.
  color: white # blue, green, pink, purple, red, white, yellow.
  style: progress # progress, notched_20, notched_12, notched_10, notched_6.
  radius: 120 # Distance from the mob where the bar is visible.

# === Spawn: totems, eggs, and scheduled spawning ===
spawn:
  totem:
    enabled: false # If a 3-block totem can summon the mob.
    top: netherite_block
    middle: iron_block
    bottom: magma_block
    conditions: [ ] # Conditions for the totem to work.
  egg:
    enabled: true # If the mob has a spawn egg.
    conditions: [ ] # Conditions for the egg to work. Not-met-lines show on the egg.
    item: evoker_spawn_egg unbreaking:1 hide_enchants # The spawn egg item.
    name: "&cNecrotic Soldier&f Spawn Egg"
    lore:
      - ""
      - "&8&oPlace on the ground to"
      - "&8&osummon a &cNecrotic Soldier"
    craftable: true # If the spawn egg can be crafted.
    recipe-permission: "ecomobs.craft.necrotic_soldier" # Optional. Permission required to craft the egg.
    shapeless: false # Optional. Whether the recipe is shapeless, defaults to false.
    recipe:
      - iron_block
      - netherite_block
      - iron_block
      - air
      - ecoitems:boss_core ? nether_star
      - air
      - iron_block
      - netherite_block
      - iron_block
  scheduled:
    enabled: false # If the mob spawns at fixed points on a timer.
    points:
      - id: arena
        world: world
        x: 0.5
        y: 64
        z: 0.5
    max-alive: 1 # The most mobs from one point alive at once.
    interval:
      min: 1800 # Seconds, picked at random between min and max.
      max: 3600
    conditions: [ ] # Conditions the point must meet when a spawn is due.
    broadcast: [ ] # Lines sent to all players when the mob spawns at a point.
```

### Mob info

The top-level fields define what the mob is and how it identifies itself.

```yaml
mob: zombie attack-damage:90 speed:0.345 follow-range:16 health:1000 # Base entity plus stat modifiers.
category: common # The category ID. Controls natural spawning. Optional.
display-name: "&cNecrotic Soldier &7| &c%health%♥ &7| &e%time%" # Supports the internal placeholders below.
lifespan: 120 # Seconds before the mob despawns. Set to -1 to disable.
```

The `mob` line is a base entity with stat modifiers, read through the [Entity Lookup System](https://plugins.auxilor.io/the-entity-lookup-system).

:::info
`category` is optional. Leave it out and the mob never spawns naturally, but it can still be spawned with commands, eggs, totems, spawners, and [scheduled spawning](#scheduled-spawning). A `category` that names a category that does not exist still stops the mob from loading.
:::

### Equipment

If the base entity supports equipment, set an item per slot.

```yaml
equipment:
  hand: diamond_sword sharpness:2 # Remove any slot you don't want to fill.
  off-hand: shield
  head: ""
  chest: ""
  legs: ""
  feet: ""
```

### Integrations

Hook the mob into other plugins you run. Remove the blocks for plugins you don't use.

```yaml
integrations:
  levelled-mobs:
    can-level: true # Allow LevelledMobs to level this mob.
  model-engine:
    id: "" # ModelEngine model ID.
    animations: # Optional. Each takes one name or a list, picked at random each time.
      idle: [ ] # Loops while the mob stands still.
      move: [ ] # Loops while the mob moves.
      spawn: [ ] # Plays once when the mob spawns.
      melee-attack: [ ] # Plays once when the mob hits something in melee.
      ranged-attack: [ ] # Plays once when the mob shoots a projectile.
      take-damage: [ ] # Plays once when the mob is hurt.
      death: [ ] # Plays once when the mob dies.
  better-model:
    id: "" # BetterModel model ID.
    animations: # Optional. Each takes one name or a list, picked at random each time.
      idle: [ ] # Loops while the mob stands still.
      move: [ ] # Loops while the mob moves.
      spawn: [ ] # Plays once when the mob spawns.
      melee-attack: [ ] # Plays once when the mob hits something in melee.
      ranged-attack: [ ] # Plays once when the mob shoots a projectile.
      take-damage: [ ] # Plays once when the mob is hurt.
      death: [ ] # Plays once when the mob dies.
  libs-disguises:
    id: "" # LibsDisguises disguise ID.
```

:::tip Model animations
`model-engine` and `better-model` take the same `animations`. `idle`, `move` and `death` replace the model's own animations for those states, so the model switches between them and finishes its death animation by itself. The others play once on their event. Give a list, e.g. `melee-attack: [ swipe, slam ]`, to pick one at random each time. For anything else, such as a stage starting, use the `play_animation` effect in that stage's effects.
:::

### Custom AI

Replace or extend the mob's behaviour with custom goals.

```yaml
custom-ai:
  clear: false # If true, custom AI replaces the vanilla entity AI.
  target-goals: [ ] # How the mob decides who to attack.
  entity-goals: [ ] # How the mob moves and behaves.
```

Target goals decide who the mob attacks. Entity goals decide how it moves and behaves. Each goal has a key, a priority, and arguments:

```yaml
entity-goals:
  - key: minecraft:tempt
    priority: 2 # Lower runs first, so 0 is the top priority.
    args:
      items: # Item lookup strings, so custom items work too.
        - ecoitems:dark_blade
      speed: 0.6
      canBeScared: false
```

Every goal, with its arguments, is listed under **Entity Goals** and **Target Goals** in the wiki sidebar.

:::tip EcoBosses target modes
The EcoBosses `target` modes are target goals now, such as `ecomobs:closest_player`, `ecomobs:random_player` and `ecomobs:top_damager_player`. Give one a lower priority number than the vanilla target goals, or set `clear: true`, so the mob always uses it.

```yaml
custom-ai:
  target-goals:
    - key: ecomobs:closest_player
      priority: 0
      args:
        range: 40 # The distance to scan for players.
        interval: 10 # The time to wait between choosing a target, in ticks.
```
:::

### Effects

Each key is a trigger; the effects you list under it fire when that trigger happens. Some run from the perspective of the entity, others from the player, marked per line.

```yaml
effects:
  permanent-effects: [ ] # Always active. Run as the entity.
  spawn: [ ] # On spawn. Run as the entity.
  interact: [ ] # On player interact. Run as the player.
  melee-attack: [ ] # On player melee attack. Run as the player.
  take-damage: [ ] # When the mob takes damage. Run as the entity.
  death: [ ] # When the mob dies. Run as the entity.
  kill: [ ] # When a player kills the mob. Run as the player.
```

Display-name placeholders and the top-damager placeholders (`%top_damager_<place>_name%`, `%top_damager_<place>_damage%`, `%top_damager_<place>_display%`) work inside effects.

:::danger Effects are their own system
Effects and conditions are a shared system across every eco plugin, configured the same way everywhere.

- [Configuring an Effect](https://plugins.auxilor.io/effects/configuring-an-effect)
- [Configuring an Effect Chain](https://plugins.auxilor.io/effects/configuring-a-chain)
:::

### Damage stages

Optional. Splits the fight into ordered phases. Each stage is drained by one of three **modes**, and can run effects when it begins and ends. Leave the section out entirely for a normal mob that simply loses health.

```yaml
damage-stages:
  1:
    mode: health # Absorbs damage.
    health: 600 # The damage this stage absorbs before it ends.
    start-effects: [ ]
    end-effects: [ ]
  2:
    mode: hits # Takes a fixed number of hits, whatever the weapon.
    required-hits: 20 # The hits this stage takes before it ends.
    player-only: true # If false, fire, lava, and other mobs also cost hits.
    start-effects: [ ]
    end-effects: [ ]
  3:
    mode: trigger # Drained by anything you can count, not by damage.
    required-count: 30 # The count this stage takes before it ends.
    radius: 32 # How far from the mob a player has to be for their count to land.
    count-methods:
      - trigger: mine_block
        value: 1
        filters:
          blocks:
            - coal_ore
    start-effects: [ ]
    end-effects: [ ]
```

A `hits` stage is the reason this exists: with `required-hits: 20`, the stage takes exactly twenty hits whether the attacker punches barehanded or swings a maxed netherite sword.

The keys order the stages. Any key that is not a number is ignored, and gaps are fine: `1`, `5`, `10` runs in that order.

The mob's health, set in the `mob` lookup string, becomes a display mirror of overall stage progress. The boss bar drains once across the whole fight, with each stage taking an equal share of it, and healing the mob cannot buy it extra progress.

| Key | Mode | Meaning |
| --- | --- | --- |
| `mode` | all | `health`, `hits`, or `trigger` |
| `health` | `health` | The damage the stage absorbs. Must be greater than 0 |
| `required-hits` | `hits` | The hits the stage takes. Must be at least 1 |
| `player-only` | `hits` | If `true`, only player damage costs a hit |
| `required-count` | `trigger` | The count the stage takes. Must be greater than 0 |
| `radius` | `trigger` | How far the stage reaches from the player who earned a count, in blocks. Defaults to 32 |
| `count-methods` | `trigger` | What counts toward the stage. At least one is required |
| `start-effects` | all | Effects run when the stage begins |
| `end-effects` | all | Effects run when the stage ends |

#### Modes

**`health`**: a pool of damage. Every point of damage from any source drains it, whoever or whatever dealt it.

**`hits`**: a fixed number of hits, whatever the weapon. Each hit costs exactly one, so the stage lasts the same number of swings no matter how hard they land. With `player-only: true` only player damage counts, and everything else is cancelled outright; with `player-only: false` fire, lava, and other mobs each cost a hit too.

**`trigger`**: drained by anything libreforge can count, rather than by damage. The mob is untouchable for the length of the stage: hits still flinch it, knock it back, and fire its `take-damage` effects, but they move the stage not at all. It ends when its `count-methods` have delivered `required-count`.

#### Trigger stages and `count-methods`

`count-methods` is a list of libreforge counters, the same system EcoJobs and EcoSkills use for their own progress. Each entry names a `trigger`, and optionally `filters`, `conditions`, and either a `value` or a `multiplier`:

```yaml
damage-stages:
  1:
    mode: trigger
    required-count: 500
    radius: 48
    count-methods:
      # Every soul sand mined near the boss counts for one.
      - trigger: mine_block
        value: 1
        filters:
          blocks:
            - soul_sand
          player_placed: false
      # Every wither skeleton killed near the boss counts for twenty-five.
      - trigger: kill
        value: 25
        filters:
          entities:
            - wither_skeleton
    start-effects:
      - id: send_message
        args:
          message: "&8The Hollow King is shielded! Feed the altar to break it."
```

See [Configuring an Effect](https://plugins.auxilor.io/effects/configuring-an-effect) for the full trigger, filter, and condition lists.

A count is earned by a player, so the stage has to decide which mob it belongs to. Every mob of that type **within `radius` blocks of the player**, and currently in that stage, receives it. Two players fighting the same boss both feed it; a boss on the other side of the world is untouched. Set `radius` deliberately: too large and unrelated activity drains the fight, too small and players have to stand on top of the mob.

Counts also place the player on the mob's top-damager board, so `%top_damager_1_name%` names whoever fed the altar hardest, not only whoever hit the boss hardest. They are credited raw, in whatever the counter counted: a `value: 25` count adds 25. That is the same convention a `hits` stage uses, where one hit credits one, so a mob mixing modes ranks players on a mix of units. Keep the `value` of a stage's count methods roughly in scale with the damage the mob's `health` stages take if you want one board to read sensibly across the whole fight.

:::caution Every trigger stage needs a way out
A `trigger` stage cannot be damaged down. If its `count-methods` can never fire (a trigger nobody can reach, a filter that matches nothing), the mob is invulnerable forever. EcoMobs rejects a `trigger` stage with no valid count method at load, but it cannot tell whether the ones you wrote are actually reachable.
:::

Stage 1's `start-effects` run when the mob spawns. Every other transition runs the finished stage's `end-effects` and then the next stage's `start-effects`, and the last stage's `end-effects` run as the mob dies.

Stage effects run as the mob, with the mob as the victim and the player whose hit ended the stage as the player. On spawn there is no player. Use mutators and the `aoe` effect to retarget, for example to announce a phase to everyone fighting:

```yaml
start-effects:
  - id: aoe
    args:
      shape: circle
      radius: 30
      effects:
        - id: send_message
          mutators:
            - id: victim_as_player
          args:
            message: "&cStage 2 begins!"
```

:::info
Damage that overflows a stage is discarded at the boundary, so a stage always begins at full and one huge hit can never skip a phase.

Arrows, tridents, and player-primed TNT all count as player damage, credited to the player who fired or placed them.
:::

### Defence

Control mounting and scale incoming damage per cause.

```yaml
defence:
  can-mount: true # If the mob can enter boats, minecarts, etc.
  damage-modifiers: # Multiply incoming damage by cause.
    fire_tick: 1
    lava: 1
    entity_explosion: 1
```

#### Damage modifiers

Each key is a damage cause, and each value multiplies the damage the mob takes from that cause. `1` is vanilla damage, `0.5` is half, `2` is double, and `0` makes the mob immune to it. Any cause you leave out stays at `1`, so you only need to list the ones you want to change.

Keys are the lowercase name of a Spigot `EntityDamageEvent.DamageCause` value: `FIRE_TICK` is written `fire_tick`. The full list is on the [`DamageCause` javadoc](https://hub.spigotmc.org/javadocs/spigot/org/bukkit/event/entity/EntityDamageEvent.DamageCause.html), and every value on it works here, not only the ones in the example file.

The ones worth reaching for:

| Cause | Damage from |
| --- | --- |
| `entity_attack` | A melee hit from a player or mob |
| `entity_sweep_attack` | A sword sweep hitting the mob as a secondary target |
| `projectile` | Arrows, tridents, snowballs, and other thrown or fired projectiles |
| `magic` | Potions of Harming, Instant Damage arrows, evoker fangs |
| `entity_explosion` | Creepers, ghast fireballs, end crystals, other mobs |
| `block_explosion` | TNT and beds |
| `fire` | Standing in fire |
| `fire_tick` | Burning, once alight |
| `lava` | Standing in lava |
| `hot_floor` | Magma blocks |
| `fall` | Falling |
| `drowning` | Being underwater without air |
| `suffocation` | Being inside a solid block |
| `lightning` | A lightning strike |
| `thorns` | The Thorns enchantment on whoever the mob hit |
| `void` | Falling out of the world |
| `custom` | Damage another plugin dealt with no vanilla cause |

A boss that should ignore its own arena hazards is a few lines:

```yaml
defence:
  can-mount: false
  damage-modifiers:
    fire: 0 # Immune to its own fire.
    fire_tick: 0
    lava: 0
    hot_floor: 0
    projectile: 0.25 # Bows barely scratch it - melee or nothing.
    magic: 2 # But splash potions hurt twice as much.
```

:::info
The multiplier applies to the base damage, before armour, resistance, and enchantment protection are taken off, so the reductions scale with it and a `0.5` modifier really does halve the damage that lands.

It only affects damage the mob **takes**. To change the damage it **deals**, set `attack-damage` in the `mob` lookup string, or use the `melee_attack` trigger under `effects`.
:::

:::warning
On a mob with damage stages, a modifier only changes how fast a `mode: health` stage drains. A `mode: hits` stage counts the hit whatever the multiplier is, including `0`: the whole point of a hits stage is that the weapon and the damage do not matter. Use `player-only: true` on the stage if you want hazards to stop counting.

Do not use negative values. Set `0` for immunity.
:::

### Drops

Set the experience and item drops awarded on death. Group several items under one `chance` to roll them together.

```yaml
drops:
  experience: 30 # Experience dropped on death.
  items:
    - chance: 100 # Percent chance for this group to drop.
      items:
        - diamond_sword unbreaking:1 name:"Example Sword"
```

### Boss bar

Give the mob an on-screen health bar visible within a radius.

```yaml
boss-bar:
  enabled: true # If the mob shows a boss bar.
  color: white # blue, green, pink, purple, red, white, yellow.
  style: progress # progress, notched_20, notched_12, notched_10, notched_6.
  radius: 120 # Distance from the mob where the bar is visible.
```

### Spawn

Let players summon the mob with a 3-block totem, a spawn egg, or both, and spawn it at fixed points on a timer with `scheduled`. A totem is used up when it summons its mob: the three blocks are removed and only one mob spawns.

```yaml
spawn:
  totem:
    enabled: false # If a 3-block totem can summon the mob.
    top: netherite_block
    middle: iron_block
    bottom: magma_block
    conditions: [ ] # Conditions for the totem to work.
  egg:
    enabled: true # If the mob has a spawn egg.
    conditions: [ ] # Conditions for the egg. Not-met-lines show on the egg.
    item: evoker_spawn_egg unbreaking:1 hide_enchants # The spawn egg item.
    name: "&cNecrotic Soldier&f Spawn Egg"
    craftable: true # If the spawn egg can be crafted.
    recipe-permission: "ecomobs.craft.necrotic_soldier" # Optional. Permission to craft the egg.
    shapeless: false # Optional. Whether the recipe is shapeless, defaults to false.
    recipe: # 9 slots for shaped, any order for shapeless.
      - iron_block
      - netherite_block
      - iron_block
      - air
      - ecoitems:boss_core ? nether_star
      - air
      - iron_block
      - netherite_block
      - iron_block
```

A spawn egg fired from a dispenser checks its `conditions` against the nearest player within 5 blocks. If the egg has conditions and no player is that close, the egg stays in the dispenser.

:::tip
We support shaped and shapeless recipes. Check out [Recipes](https://plugins.auxilor.io/the-item-lookup-system/recipes) for more info on how to configure these.
:::

#### Scheduled spawning

Spawns the mob at fixed points, such as a boss arena, without natural spawning. Each point spawns one mob per interval while it has fewer than `max-alive` of its mobs alive. The interval counts from the most recent spawn or death at that point, so a boss killed right after it spawns still waits a full interval before the next one.

```yaml
spawn:
  scheduled:
    enabled: true # If scheduled spawning should be enabled.
    points: # The places this mob spawns at.
      - id: arena
        world: world
        x: 120.5
        y: 64
        z: -340.5
        max-alive: 2 # Optional. Overrides max-alive for this point.
    max-alive: 1 # The most mobs from one point that can be alive at once.
    interval: # The seconds to wait after a spawn or a death before the next spawn, picked at random between min and max.
      min: 1800
      max: 3600
    conditions: [ ] # The conditions the point must meet when a spawn is due. When they are not met, the spawn waits and tries again.
    broadcast: # The lines sent to all players when this mob spawns at a point. Leave empty to send nothing.
      - "%mob% &fhas appeared at &e%point%&f!"
```

| Key | Meaning |
| --- | --- |
| `enabled` | If the mob spawns at its points |
| `points[].id` | The point ID, used in `/ecomobs schedule`. Lowercase letters, numbers, and underscores only, unique within the mob |
| `points[].world` | The world the point is in. Points in a world that is not loaded wait until it is |
| `points[].x`, `y`, `z` | Where the mob spawns |
| `points[].max-alive` | Optional. Overrides `max-alive` for this point |
| `max-alive` | The most mobs from one point alive at once. Defaults to 1 |
| `interval.min`, `interval.max` | The seconds between spawns, picked at random between the two |
| `conditions` | Conditions checked when a spawn is due |
| `broadcast` | Lines sent to every online player when the mob spawns at a point |

These placeholders work in `broadcast`:

| Placeholder | Value |
| --- | --- |
| `%mob%` | The display name of the mob |
| `%point%` | The point ID |
| `%world%` | The point's world |
| `%x%`, `%y%`, `%z%` | The block coordinates of the point |

:::info
A point only spawns while its chunk is loaded and mobs are active there, so nothing spawns in an empty area, and EcoMobs never loads chunks to spawn a mob. Points remember their mobs and timers across restarts, so a restart never spawns extra mobs. Mobs from scheduled spawning never despawn because players are far away, but their `lifespan` still applies.
:::

## Internal placeholders

These placeholders work in the `display-name` and in effects on this mob.

| Placeholder | Value |
| --- | --- |
| `%health%` | The current health of the mob |
| `%max_health%` | The max health of the mob |
| `%health_percent%` | The percentage of health the mob has |
| `%stage%` | The current damage stage, 1-based (`0` on a mob with no stages) |
| `%max_stages%` | The number of damage stages (`0` on a mob with no stages) |
| `%stage_percent%` | The percentage of the current stage completed |
| `%hits%` | The hits left in the current stage (`0` outside a `hits` stage) |
| `%max_hits%` | The hits the current stage takes (`0` outside a `hits` stage) |
| `%hits_percent%` | The percentage of the current stage's hits left (`100` outside a `hits` stage) |
| `%count%` | The count left in the current stage (`0` outside a `trigger` stage) |
| `%max_count%` | The count the current stage takes (`0` outside a `trigger` stage) |
| `%count_percent%` | The percentage of the current stage's count left (`100` outside a `trigger` stage) |
| `%time%` | The time left before the mob despawns (`minutes:seconds`) |
| `%nearby_players%` | The number of players within `nearby-players-radius` of the mob, not counting spectators or players hidden by a vanish plugin that sets the `vanished` metadata |
| `%attackers%` | The number of players on the mob's top damager board. A player counts once their first hit on the mob has landed. In a `trigger` stage hits do not count, and a player counts once they add to the stage's count instead. The count starts again when the mob's chunk unloads, and for the next mob in a stack. It is always `0` in `despawn` effects |
| `%top_damager_<place>_name%` | The name of the top damager in that place (empty if nobody placed there) |
| `%top_damager_<place>_damage%` | The contribution of the top damager in that place (`0` if nobody placed there). A staged mob ranks players in whatever each stage counts: damage in `health`, one per hit in `hits`, and the count itself in `trigger` |
| `%top_damager_<place>_display%` | The display name of the top damager in that place (empty if nobody placed there) |

The number of places is set by `top-damager-places` in `config.yml`, and defaults to 10.

The radius for `%nearby_players%` is set by `nearby-players-radius` in `config.yml`, and defaults to 32 blocks. On Folia, players in a different region from the mob are not counted, even inside the radius.

### Scaling with the number of players

Use `%nearby_players%` or `%attackers%` in a `damage_multiplier` effect to make a mob harder for groups. This mob deals 10% more damage with direct hits and takes 5% less damage for each player nearby after the first. The inner `max(0, ...)` keeps the normal damage when nobody is in the radius, such as when an archer attacks from far away:

```yaml
effects:
  damage-player:
    - id: damage_multiplier
      args:
        multiplier: "1 + max(0, %nearby_players% - 1) * 0.1"
  take-damage:
    - id: damage_multiplier
      args:
        multiplier: "max(0.25, 1 - max(0, %nearby_players% - 1) * 0.05)" # Never below a quarter.
```

Both placeholders are only filled in when an effect runs from a trigger, so they do not work in `permanent-effects`.

In `take-damage` effects, `%attackers%` does not include the current hit, so a player's first hit uses the count from before they joined.

`damage-player` only runs when the mob itself hits a player, so the example does not change the damage of arrows or other projectiles.

On a mob with `damage-stages`, the `take-damage` multiplier only slows down `health` stages. A `hits` stage loses one hit whatever the damage, and a `trigger` stage ignores damage.

The top damager placeholders also work in effects from other libreforge plugins, such as EcoJobs, EcoSkills or EcoItems, on any trigger whose victim is an EcoMobs mob. For example, a `kill` trigger can pay the killer by their rank on the board.

:::tip Troubleshooting
- **Mob won't load?** Check the ID rules above; the file name must be lowercase letters, numbers, and underscores only.
- **Mob loads but never spawns naturally?** It needs a `category` whose spawning `type` is `replace` or `custom`; a missing or `none` category means no natural spawning.
- **Scheduled mob not spawning?** Run `/ecomobs schedule list` to see each point's alive count and when it spawns next. A point only spawns while its chunk is loaded.
- **Spawn egg won't craft?** Confirm `craftable: true` and that the crafting player has the `recipe-permission` if you set one.
- **Equipment ignored?** The base entity must support that slot; not every vanilla mob wears armour or holds items.
- **Staged mob dying too fast or not at all?** Check every stage has the key its `mode` needs: `health` for `mode: health`, `required-hits` for `mode: hits`. A stage whose key is not a number is skipped entirely.
:::

<hr/>

## Where to go next

- **Defaults:** the shipped mobs live [here](https://github.com/Auxilor/EcoMobs/tree/master/eco-core/core-plugin/src/main/resources/mobs).
- **Spawning:** [How to Make Mob Categories](how-to-make-mob-categories) to control where and how mobs appear.
- **Commands:** [Commands and Permissions](commands-and-permissions) for spawning and giving mobs.
- **Effects:** [Configuring an Effect](https://plugins.auxilor.io/effects/configuring-an-effect) to bring the effects section to life.