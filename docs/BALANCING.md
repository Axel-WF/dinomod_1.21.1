# Balancing

**Status:** collecting, not started. Step 2 of the [roadmap](ROADMAP.md).

One round for all animals together, so that they fit each other. Until then this is only a list of what the owner noticed while playing.

## What a fight should be like

- Dangerous, but there is always something one can do: run, hide, block or fight back.
- Good armor has to be worth it, against everything.
- The harder the difficulty, the harder the bite. Hard may be hard.

## Noticed

| Animal | What happens | Idea, not decided |
|---|---|---|
| Pachycephalosaurus | It stuns and slows again and again. One cannot get away, only fight back or die | After a stun nobody can be stunned again for some seconds |
| Allosaurus | The bleeding ignores armor and lasts long. The owner died in netherite with Protection IV, on easy | Armor makes it weaker, it is over sooner, and something stops it, for example a bandage |

## Good as it is

- **Tyrannosaurus against Triceratops:** with equal points he wins, 40 of 40 fights. He has 330 health and 35 attack.
- **Tyrannosaurus against a player:** the owner likes the bite, and that he loses somebody who jumps into a hole. One without points, against netherite:

| Bites until one dies | Easy | Normal | Hard |
|---|---|---|---|
| Netherite | 4 | 2 | 1 |
| Netherite with Protection IV | 9 | 4 | 2 |

These are calculated. On easy the owner counted 4 to 5 without Protection.

## To look at

- Every animal against a player in iron, diamond and netherite, on all three difficulties. The owner tests on easy.
- Damage that ignores armor: bleeding, venom, and whatever else there is.
- Everything that takes away control: stunning, slowing, pinning, holding, dragging. How long it lasts, how often it can come again, and what gets one out of it.
- How long the [50 levels](STATS.md) take.
- Minecraft allows 1024 health. A Tyrannosaurus gets there with about 105 points in health, a Brachiosaurus with 72.

Tests: `HitTest_balance.java` and `HitTest_rexfight.java`.
