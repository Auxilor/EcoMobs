---
title: "ecomobs:random_teleport"
---

Allows a mob to teleport around randomly.

## Example config

```yaml
- key: ecomobs:random_teleport
  priority: 0
  args:
    interval: 20 # The time to wait between teleportation attempts (in ticks).
    range: 8 # The range to teleport within.
```