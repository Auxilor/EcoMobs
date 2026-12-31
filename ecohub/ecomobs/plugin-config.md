---
title: "Plugin Config"
sidebar_position: 8
---

The main settings for EcoMobs live in `config.yml`, found at `/plugins/EcoMobs/config.yml`. It controls the custom spawning loop, mob and spawner stacking, how spawners tick, the spawner item display, and the particle animations spawners can use. Edit the file and run `/ecomobs reload` to apply your changes.

The stacking and spawner blocks have pages of their own ([Mob Stacking](mob-stacking), [Spawner Stacking](spawner-stacking), and [Custom Spawners](custom-spawners)), which cover what each setting does in the world rather than just what it is.

## Default config.yml

```yaml
discover-recipes: true # If spawn-egg recipes are auto-unlocked in the recipe book.

top-damager-places: 10 # How many %top_damager_<place>_...% placeholders to generate.

nearby-players-radius: 32 # How close to a mob, in blocks, a player has to be to count towards %nearby_players%.

custom-spawning:
  spawn-rate: 12 # Ticks between spawn attempts. 20 ticks = 1 second, higher = rarer.
  radius-around-player: 32 # Radius in blocks to generate spawn points around each player.
  max-points-per-player: 8 # Max spawn points generated per player.
  max-mobs-per-player: 24 # Max custom mobs alive per player.
  max-attempts: 64 # Max tries to generate a valid spawn point per player.

stacking: # Merges nearby mobs of the same kind into one entity. See Mob Stacking.
  enabled: true
  radius: 8 # How far to look for a stack to merge into.
  max-size: 64 # The most mobs one stack can hold.
  mob-overrides: [] # Mobs with their own max-size.
  sweep-rate: 100 # Ticks between sweeps for mobs that drifted together after spawning.
  max-merges-per-tick: 20 # The most merges done in one tick. Leftovers merge on later ticks. 0 is no limit.
  kill-whole-stack: false # True kills and pays out the whole stack at once.
  hide-death-animation: false # True takes the corpse away instead of playing the death animation.
  match-age: true # Whether babies and adults are kept in separate stacks.
  spawner-mobs-only: false # Whether only mobs from spawners stack.
  natural-spawner-mobs: true # Whether mobs from natural spawners, such as dungeon spawners, stack.
  nameplate: "&f%name% &7x%size%" # Shown above a stack; %size% and %name%.
  blacklist: # Never stacks. EcoMob IDs and vanilla entity types both work.
    - villager
    - wandering_trader
    - ender_dragon
    - wither
  exclude: # Set any to false to let that group stack anyway.
    tamed: true # Pets and other tamed mobs.
    leashed: true # Mobs on a lead.
    mounted: true # Mobs riding something else.
    ridden: true # Mobs carrying passengers.
    named: true # Mobs already named, by a name tag or another plugin.

spawners: # How spawners tick. See Custom Spawners.
  tick-rate: 5 # Ticks between spawner loop runs.
  redstone-deactivates: true # Whether a powered spawner stops spawning.
  allow-jockeys: false # Whether spawner mobs keep vanilla's random mounts/riders (chicken and spider jockeys).
  allow-babies: true # Whether spawner mobs can spawn as babies.
  spawn-one-hit: false # Whether mobs from placed spawners spawn with one heart. Natural spawners excluded.
  adopt-vanilla-spawners: true # Whether world-generated spawners get EcoMobs data, so they can stack and be picked up.
  max-mobs-per-chunk: 50 # Entities of the spawner's own mob a chunk can hold before its spawners stop. Same type only. Counts entities, NOT summed stack sizes. 0 is off.
  spawn-attempts: 10 # Random spots tried per mob before it is given up on.
  vertical-range: 1 # Blocks above and below the spawner a mob can be placed.
  cycle-particles: # A puff on the spawner each cycle. Any eco particle.
    spawn: { enabled: true, particle: flame, amount: 10 } # Mobs were spawned.
    blocked: { enabled: true, particle: smoke, amount: 10 } # Spawn requirements stopped the cycle.
    redstone: { enabled: true, particle: "rgb:ff0000", amount: 10 } # Switched off by redstone.
  vanilla-spawners: # Settings vanilla and adopted spawners tick with, where they still have vanilla's stock values.
    delay-min: 100
    delay-max: 400
    spawn-count: 4
    spawn-range: 4
    player-range: 16
    max-nearby: 6
    pickup: silk_touch # What breaking an adopted spawner gives back: allow, silk_touch or deny.
    no-ai-when-mined: true # Whether the spawner item a natural spawner gives back when mined has no-ai on.
    placed-xp: false # Whether breaking a spawner a player has placed drops XP.
  checks: # The spawn requirements. Every default is what vanilla does.
    spawn-space: true # Whether a mob needs room where it would spawn.
    solid-ground: false # Whether a mob needs solid ground. Vanilla spawners do not require it.
    max-nearby: true # Whether the nearby-mob cap applies.
    player-range: true # Whether a player has to be in range for the spawner to count down.
    light-level: true # Whether mobs that need darkness are held to it.
    max-light-level: 0 # The most block light a darkness-spawning mob tolerates.
    max-sky-light: 7 # The most overall light (sky dimmed for time of day, or block light) a darkness-spawning mob tolerates.
    light-dimensions: [normal] # Dimensions darkness is enforced in.
    dim-light-mobs: [blaze, silverfish] # Mobs held to dim light instead of darkness.
    dim-light-max: 11 # The most light dim-light-mobs tolerate.
    short-mobs: [cave_spider, silverfish, ...] # Mobs that fit in one block, so only need that block clear.

water-sensitivity: # Stops water hurting mobs and endermen teleporting from it. See Mob Behaviour.
  enabled: false
  mobs: [enderman, blaze]

sunlight-burning: # Stops mobs burning in daylight. See Mob Behaviour.
  enabled: false
  spawner-mobs-only: false # Only keep mobs from spawners from burning.
  mobs: [zombie, zombie_villager, skeleton, stray, bogged, drowned, phantom]

spawner-stacking: # Merges identical spawners into one block. See Spawner Stacking.
  enabled: true
  max-size: 64 # The most spawners one stack can hold.
  mob-overrides: [] # Mobs whose spawners have their own max-size or enabled.
  hologram:
    enabled: true
    look-at-only: false # Show only to a player aiming at the spawner.
    look-at-distance: 5 # How far away that still counts. Only used with look-at-only.
    height: 1.5 # Blocks above the spawner to float the text.
    move-when-covered: true # Move the text below a column with a block on top and room for it underneath.
    line: "&f%size%x &7%mob_formatted% Spawner" # One line per mob in the column.
    header: "" # Shown above the lines. Leave empty for none.

spawner-display: # The held/placed spawner item's name and lore. Supports the placeholders shown.
  title: "&f%mob% Spawner"
  lore:
    - "&8Mob: &f%mob%"
    - "&8Delay: &f%delay_min%-%delay_max% ticks"
    - "&8Radius: &f%radius%"
    - "&8Player Range: &f%player_range%"
    - "&8Count: &f%count%"
    - "&8Max Nearby: &f%max_nearby%"
    - "&8Pickup: &f%pickup%"
    - "&8Particle: &f%particle%"
    - "&8Explosion-Proof: &f%explosion_proof%"
    - "&8No AI: &f%no_ai%"
  stacked-lore: # Added only when the item holds more than one spawner.
    - "&8Stack: &f%size%&8/&f%max_stack_size%"

animations: # Reusable particle motion shapes, referenced by spawner-animations below.
  circle:
    spirals-per-second: 0.5 # How fast the particle orbits.
    radius: 1.0 # Orbit radius in blocks.
    height: 0.5 # Height above the spawner.
    count: 1 # Particles emitted per step.
  spiral:
    spirals-per-second: 0.5 # How fast the particle orbits.
    rises-per-second: 0.3 # How fast the spiral climbs.
    radius: 1.0 # Orbit radius in blocks.
    height: 0.5 # Base height above the spawner.
    count: 1 # Particles emitted per step.
  double_spiral:
    spirals-per-second: 0.5 # How fast each particle orbits.
    rises-per-second: 0.3 # How fast the spirals climb.
    radius: 1.0 # Orbit radius in blocks.
    height: 0.5 # Base height above the spawner.
    count: 1 # Particles emitted per step.
  tilted_rings:
    spirals-per-second: 0.5 # How fast the ring rotates.
    radius: 1.0 # Ring radius in blocks.
    x-offset: 0.5 # Horizontal tilt offset.
    y-offset: 0.5 # Vertical tilt offset.
    count: 1 # Particles emitted per step.
  twirl:
    small-radius: 0.2 # Inner radius in blocks.
    large-radius: 1.0 # Outer radius in blocks.
    ticks: 40.0 # Duration of one twirl cycle in ticks.
    start-height: 0.0 # Height the twirl starts at.
    end-height: 1.0 # Height the twirl ends at.
    spirals-per-second: 0.5 # How fast the particle orbits.
    count: 1 # Particles emitted per step.

spawner-animations: # Named animations players can pick via the spawner particle attribute.
  circle_flame:
    particle: flame # The Bukkit particle to draw.
    type: circle # The animation shape from the animations block above.
  spiral_end_rod:
    particle: end_rod # The Bukkit particle to draw.
    type: spiral # The animation shape from the animations block above.
```

<hr/>

## Where to go next

- **Spawners:** [Custom Spawners](custom-spawners) for attributes and how spawners tick.
- **Stacking:** [Mob Stacking](mob-stacking) and [Spawner Stacking](spawner-stacking).
- **Commands:** [Commands and Permissions](commands-and-permissions) for giving and modifying spawner items.
- **Make a mob:** [How to Make a Custom Mob](how-to-make-a-custom-mob).
- **Spawning behaviour:** [How to Make Mob Categories](how-to-make-mob-categories).