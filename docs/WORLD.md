# World

**Status:** planned, nothing of it is built yet. The trees are designed, as pictures.

Vanilla's land is too small and too crowded for giants. A normal forest tries to place 10 trees in every chunk, and a Tyrannosaurus is 22 blocks long. So the mod gets land of its own.

## Decided by the owner

- Larger biomes, flatter land, and more room to roam.
- Fewer trees, but large and thick prehistoric ones.
- They are made of vanilla blocks, not of new models.
- **They fall when they are chopped** and become normal wood blocks.
- **A Tyrannosaurus only knocks down small trees.** Giant ones stop everybody, so a thick trunk is a place to hide.

## The trees

| Tree | Blocks | Height | Width | Leaves from | For |
|---|---|---|---|---|---|
| Redwood | Spruce | 57 | 19 | 20 | Taigas, large forests |
| Araucaria | Dark oak | 37 | 26 | 21 | Dry land, hills |
| Ancient oak | Oak | 31 | 37 | 17 | Forests, plains |
| Swamp cypress | Mangrove | 33 | 27 | 17 | Swamps |
| Tree fern | Jungle | 11 | 7 | 9 | Between the giants |

- The shapes come from `design_trees.py` in the tools folder, which also draws the pictures in `tree previews`. The owner likes them. Only the tree fern needs another round.
- A Tyrannosaurus is about 11 blocks high, so it fits under all but the tree fern.
- **Leaves decay when they are more than 6 blocks away from a log,** counted from side to side and never across a corner. The script leaves those out. They must not be `persistent`, or dinosaurs cannot walk through them.
- About one giant tree per two chunks leaves enough room.
- `TreeBreaker` takes away at most 256 logs. A redwood has about 1400, so without a rule for giant trees its top would stay in the air.

## Order

1. **Larger biomes and flatter land.** Vanilla's "Large Biomes" is a good start: the same land with noises that are four times as wide.
2. **The giant trees,** and fewer of the small ones.
3. **Falling trees.**
4. Biomes of our own, like fern plains.

All of this only changes new land. A world that already exists would get walls where old and new land meet, so it needs a world type of its own.
