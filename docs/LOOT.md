# Loot

**Status:** built, see the [README](../README.md#loot). Open are uses for the trophies and everything that has to come from [other animals](#not-from-dinosaurs).

## Rules

Decided by the owner:

- **Dinosaurs only drop what a dinosaur would have.** No vanilla item is forced onto them just because something else needs it. What is missing comes from insects, mammals, fish and so on, once they are planned. The dinosaurs so far are there to test the mechanics.
- Big ones leave a carcass instead of a pile of items.

And from building it:

- Few new items, and bones and feathers stay vanilla's.
- Big animals pay for the danger, but not in proportion. A Tyrannosaurus has as much health as 33 cows and gives about as much meat as 6 or 7.
- Something from every species that only it has.

## What each one drops

For an adult. Trophies only drop when a player or his dinosaur made the kill.

| | Raw meat | Raw prime meat | Thick hide | Bones | Also | Trophy |
|---|---|---|---|---|---|---|
| Tyrannosaurus | 8 to 12 | 2 to 4 | 4 to 6 | 4 to 6 | | 1 to 2 teeth |
| Spinosaurus | 8 to 12 | 2 to 4 | 4 to 6 | 4 to 6 | | 1 spine |
| Triceratops | 10 to 14 | 2 to 3 | 5 to 7 | 4 to 6 | | 1 to 2 horns |
| Ankylosaurus | 10 to 14 | 2 to 3 | 4 to 6 | 5 to 7, with his armor | | His tail club |
| Stegosaurus | 9 to 13 | 2 to 3 | 5 to 7 | 4 to 6 | | 1 to 2 tail spikes |
| Allosaurus | 5 to 8 | 1 to 2 | 3 to 4 | 3 to 4 | | 1 to 2 claws |
| Argentavis | 4 to 6 | | | 1 to 2 | 3 to 6 feathers | 1 to 2 plumes |
| Megalodon | 10 to 14 | 2 to 4 | 3 to 5 | none, sharks have cartilage | | 1 to 3 teeth |
| Mosasaurus | 10 to 14 | 2 to 4 | 4 to 6 | 4 to 6 | | 1 to 3 teeth |
| Elasmosaurus | 8 to 12 | 1 to 3 | 3 to 5 | 3 to 5 | | 1 to 3 stomach stones |
| Dunkleosteus | 7 to 10 | 1 to 2 | 3 to 5 | 4 to 6 | | 1 to 2 blades |
| Ichthyosaurus | 3 to 5 | | 1 to 2 | 1 to 2 | | 1 to 2 eye rings |
| Archelon | 6 to 9 | | 2 to 4 | 2 to 4 | | 1 beak |
| Parasaurolophus | 5 to 8 | | 2 to 3 | 2 to 4 | | Crest, 1 in 4 |
| Pachycephalosaurus | 3 to 5 | | 1 to 2 | 2 to 3 | | 1 dome, only from a male |
| Utahraptor | 2 to 4 | | 0 to 1 | 1 to 2 | 2 to 5 feathers | Sickle claw, 1 in 3 |
| Pteranodon | 1 to 3 | | | 1 to 2 | | 1 to 2 wing skins |
| Chimerarachne | 1 to 3 | | | | 4 to 8 string, 1 to 2 spider eyes | 1 to 2 fangs |
| Pulmonoscorpius | 1 to 3 | | | | 1 to 2 spider eyes, 1 venom | 1 stinger |
| Compsognathus | 0 to 1 | | | | 0 to 2 feathers | Quill, 1 in 3 |
| Smilodon | 5 to 7 | | | 1 to 3 | 1 to 3 leather | 1 to 2 saber teeth |
| Brachiosaurus | 24 to 32 | 5 to 7 | 9 to 12 | 10 to 14 | | 1 crest |
| Quetzalcoatlus | 5 to 8 | 1 to 2 | | 3 to 5 | 4 to 7 leather | 1 crest |
| Mammoth | 12 to 16 | 2 to 3 | 3 to 5 | 4 to 6 | 4 to 6 leather, 3 to 6 brown wool | 1 to 2 tusks |
| Megaloceros | 5 to 8 | | | 2 to 4 | 2 to 4 leather | 2 antlers, only from a stag that has them. He also [sheds](../README.md#giant-deer) them |
| Doedicurus | 3 to 5 | | 1 to 3 | 2 to 3 | | 1 to 2 spikes from his club |
| Deinosuchus | 11 to 15 | 2 to 4 | 5 to 7 | 4 to 6 | 3 to 5 leather | 1 to 2 scutes |

The [dodo](../README.md#dodos) gives 1 to 2 raw dodo and 1 to 3 feathers, and nothing before he is half grown. He has no trophy: his meat and his egg are already only his. What the other [small animals](../README.md#small-animals) give is in their table: vanilla's items where they fit, and no trophies.

## Fossils

They come from no animal, but from the ground: from [dig sites](../README.md#fossils) and from the giant skeletons in the bone desert. The tables are in `data/dinomod/loot_table/archaeology`, all written by `world/dig_sites.py` in the tools folder.

| Table | For | Gives |
|---|---|---|
| `fossil_<land>` | One block of every site | A fossil: 85% of a species of that land, 15% of any |
| `dig_site` | Its other blocks | Bones, flint, clay, coal, bone blocks, seldom an emerald |
| `skeleton` | The bone desert | Bones, bone blocks, flint, gold nuggets, seldom an emerald, a skull or a sniffer egg, and 1 in 10 a fossil |
| `fossil` | Used by the others | A fossil of any species |

## How it works

- One loot table per species in `data/dinomod/loot_table/entities`. Data packs can change them.
- `Carcass` collects what the table gives. It cuts the amount down for the ones that are not fully grown, and decides whether it drops or stays in the body. Who is old enough to drop anything is up to `shouldDropLoot`, see [GROWING.md](GROWING.md#behavior).
- A body is the dinosaur itself, dead, but not removed. So its colors, wounds, size and hitboxes stay without any extra code. `DinosaurEntity.isCarcass()` is known on every side, and `isAlive()` is false, so nobody hunts it.
- Every species whose grown ones have 80 health or more leaves one, from the Argentavis up. That goes by the species, so males and females do the same, and neither points nor the config change it. One that is still growing needs 100 of its own, so a half-grown Tyrannosaurus does and a baby or a half-grown Parasaurolophus does not.
- `/kill` and the void leave no body. `/kill` also removes one that is already there.
- `Food.wants` and `Food.eat` work with a body like with an item on the ground, and `ScavengeGoal` goes for both.
- Killing a big one is no instant meal (`killedEntity`), the hunter has to eat from the body. So `HuntPreyGoal` and `SmellPreyGoal` pause while `Food.findBody` finds one. Otherwise it would kill one animal after the other and never eat.
- A tame one also leaves its [remains](PROGRESSION.md#remains-and-cloning) when its body is gone (`Carcass.vanish`), or right away when it leaves none (`DinosaurEntity.die`). They are no loot, so `doMobLoot` does not matter.
- Hits by a player's dinosaur count for the player. Vanilla only does that for wolves.

## A new species

- Loot table with meat, hide, bones and a trophy. A meat eater also gets the new meat in `<species>_favorites` or `<species>_foods`.
- The trophy: `ModItems`, `en_us.json`, model and icon.

## Not from dinosaurs

With [vanilla mobs off](SPAWNING.md#vanilla-mobs) these have to come from somewhere else in the Overworld. Still open are gunpowder and honey:

| Item | Needed for | Could come from |
|---|---|---|
| String | Bows, wool, most saddles | **Done:** the Chimerarachne, and one wool of any color with a sword or an axe makes 4 |
| Wool | Every saddle, beds | **Done:** Mammoth, 8 to 12 from a tame one with shears, and Myotragus, 1 to 3 in the color of its coat |
| Leather | Books, armor, item frames | **Done:** Aurochs, Smilodon, Mammoth, Megaloceros, Deinosuchus, Quetzalcoatlus and seldom the Ailuravus. Saddles already take thick hide |
| Eggs | Cake, pumpkin pie | **Done:** the dodo, one every 5 to 10 minutes. It is in the tag `c:eggs`, and vanilla's recipes have a second one with it |
| Milk | Cake | **Done:** tame cows of the Aurochs, with a bucket |
| Fish | Pteranodon, Spinosaurus and Megalodon | **Done:** the Leptolepis gives cod. Salmon, tropical fish and pufferfish come from fishing |
| Ink | Books | **Done:** the Passaloteuthis, a belemnite, 1 to 2 |
| Slime balls | Leads, sticky pistons | **Done:** Diplocaulus, 0 to 2, and Beelzebufo, 0 to 1 |
| Rabbit hide and foot | Leather, potion of leaping | **Done:** Nuralagus |
| Spider eyes | Potions | **Done:** Pulmonoscorpius and Chimerarachne |
| Gunpowder | Rockets, TNT | Ghasts in the Nether for now |
| Phantom membrane | Repairing elytra | **Done:** the Meganeura, 1 in 10 |
| Glowstone dust, nautilus shells, turtle scutes | Lamps, conduits, turtle helmets | **Done:** the Protoluciola and the Dactylioceras, 1 in 10, and the Proganochelys, always |
| Honey | | Open |
| Totems, tridents, trial keys, maces, trading | | **Gone in the Overworld.** Open whether that matters |

Rotten flesh is not needed, because narcotics also work with a brown mushroom. Ender pearls and blaze rods still come from the Nether, so the dragon can be reached.

## Later

- Uses for the trophies: offerings for [the Great Hunt](PROGRESSION.md#the-great-hunt), weapons, better saddles, decoration.
- Armor from thick hide.
- Bones that stay behind when a body is empty.
