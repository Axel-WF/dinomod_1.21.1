# Compendium

**Status:** planned with the owner on 27.12.2026. The [book](#the-book-as-it-is-built), [amber](#amber), the [camera](#the-camera-as-it-is-built), the [skulls](#statues), the [hologram](#hologram) and the [computer](#the-computer-as-it-is-built) are built. Only the special [statues](#statues) are missing. How it works for the player is in the [README](../README.md#compendium).

A book, later a computer, with a page for every animal. It fills up with what a player has seen and done himself, and shows him what he could do next. It takes the place of levels for the player.

## Decided by the owner

- First a **book**, later a **computer** as a model in the world. Clicking it opens the same screen, a bit like a Pokédex.
- It has information about the animals, goals, research and the trophies one has collected.
- **Every player has his own.**
- **No points to spend.** This is a sandbox: whoever has the materials can build it. The compendium never locks a recipe.
- A **camera**. Its pictures go into the compendium, and pictures of an animal doing something count as research: eating, sleeping, a baby, a nest.
- A **hologram** of a dinosaur.
- **Amber** is the special material of the mod.
- **Statues** as a reward, to put up at home: the **skull** of the species in metal. A third of its page gives copper, two thirds silver, and the whole page gold.
- **The look is approved:** the book as an explorer's notebook, the skulls in metal, the hologram, and the computer with its family tree, which he loves most. The pictures are in `Blockbench-models/compendium previews`. The computer is built last.
- **Icons chosen by the owner:** the tilted book with a brass footprint and a teal ribbon, and the camera from the front in the colors of vanilla's spyglass. The camera in the hand looks like its icon: slim, without bellows, and small on the screen.
- Friends cannot show each other their pages. The book only opens a screen, it is nothing one can hand over.

Everything else is a suggestion.

## A page

It starts as a black shape with "???". Each step shows more, but the skulls are earned with [pictures](#statues):

| The player | The page shows |
|---|---|
| Sees it from close by | Name, picture, size, when it lived |
| Takes pictures of it | His pictures, and what they show: food, sleep, enemies, where it lives |
| Gets an egg, or feeds a young one | How to tame it, warmth and moisture of the egg |
| Raises it | [Stats](STATS.md), saddle, jobs, what it can do while riding |
| Breeds it | Colors it can have, mutations he has bred |
| Finds its fossil and its trophy | The skeleton next to the living animal |
| Everything | A golden page |

- **The facts are real ones,** short and in simple words. For example that the Mosasaurus gives birth, although he is a reptile.
- Text, food, warmth and biomes come from the data of the species, not from a second list. A new animal gets its page by itself.
- Whoever only wants to play can ignore it. Everything works without the book.

## Other tabs

- **Goals:** what could come next in this [stage](PROGRESSION.md#stages), three at a time, with a picture. Hints, not orders.
- **Trophies:** one of each kind. The first one only has to be picked up and is not taken away, because the [Hunt](PROGRESSION.md#the-great-hunt) needs them as offerings.
- **Fossils:** what is still missing in the museum.
- **Album:** all pictures.
- **Hunts:** later, which ones he has won.

## Book and computer

| | Book | Computer |
|---|---|---|
| Stage | 1 | 4 |
| Costs | Nothing, everybody gets one. Another one is a book and a feather | Amber, redstone, glass, iron |
| Shows | Pages, goals, album | The same, and the animals as large models that turn and move |
| Only here | | Family tree, all of his animals with their levels, search |

- **What a player knows belongs to him, not to the item.** A lost book costs nothing but a new book, and any computer shows the compendium of whoever clicks it.

## Camera

- Hold it up, look through the viewfinder, zoom, take the picture.
- **What counts as a moment:** portrait, eating, sleeping, roaring, hunting, a baby, a nest with eggs, male and female together, a herd. Some species have one of their own: the Archelon laying her eggs, her young ones on the way to the sea, the duel of Mosasaurus and Megalodon, two stags sparring, a leap out of the water.
- The compendium keeps **one picture per moment**, and asks before a new one takes its place. So it stays small.

### Is it hard?

Less than it sounds, because the picture never has to leave the computer of the player:

- **The picture** is what is on the screen anyway, without the hands and the bars. The game makes it small, about 320 x 180, and saves it as a PNG in a folder of its own, one for each world or server.
- **The server never sees it.** It only gets "I took a picture", and checks itself who was in view, how close, whether something stood in between, and what the animal was doing. That is what it remembers, so nobody can cheat with a file.
- **The price:** on another computer the pictures are missing, but not the progress. And others cannot see them. To hang a picture on a wall for everybody it would have to go to the server, in several parts, because one packet to the server only holds 32 KB. Not in the first version.
- **To check first:** with Iris and Complementary, because the owner plays with them.

## Hologram

- A **projector**, a flat block with a light. Above it floats an animal, see-through and blue, turns slowly and plays its animations.
- Small, about 2 blocks high, or in real size for those who have the room.
- Nearly everything for it exists: the [skeleton stand](ZOO.md#skeleton-stand) already draws an animal that is not there (`Likeness`) in any pose and size. New are the see-through look, the lines running through it and the moving.
- Suggestion: it shows every animal whose page is golden. That is a reward without points, and it locks nothing one needs.
- Many holograms cost as much as many animals, so they stand still when nobody is near. See-through things and shaders have to be checked together.

**Built:**

- **`Hologram`** says who it is: species, sex, a look that the player knows, a `StandPose` and the size. `StandPose.moving` lets the poses of the skeleton stand move. A new animal is in it by itself.
- **Only animals with a golden page,** which the server checks. In creative mode all of them, for whoever builds a museum. What somebody else has chosen may stay, so visitors can change its pose, but not its look.
- **`HologramFigure`** draws it. Only how light a pixel is stays, in six blue tones, so the looks differ in their patterns and not in their colors. The lines are cut into the model, so it needs no shader of its own.
- **Never its insides:** its sides are drawn from the front to the back, and each hides what is behind it, see `HologramRenderType`. Water behind a hologram is not drawn either, as with everything see-through in the game.
- **Small** is up to 2 blocks high and 3.4 long, whatever comes first. In real size its feet are up to 2.2 blocks above the ground.
- **Cheap:** it moves while somebody is within 20 blocks of its edge. Small ones are drawn up to 48 blocks away, real ones up to 96. Shader packs do not draw it a second time for its shadow, because light has none.
- **The projector** gives light 12, is made of amber, copper, iron, redstone and amethyst, and keeps nothing when it is broken.

## Statues

Called statues here, because the teeth, horns and claws in [LOOT.md](LOOT.md#what-each-one-drops) already are the trophies.

- One block, on a base with a small brass sign: the name of the animal and of the player who earned it.
- **The problem:** a Megalodon is 25 blocks long. Shrunk to one block his fins are thinner than a pixel, and the whole thing flickers.
- **So it is the skull,** the owner's idea: big eye holes, teeth and horns stay readable, and it has one color anyway. All 58 skeleton models have a bone `head`, so nobody has to make 58 new models. The Megalodon gets his jaws.
- **In metal,** so that nobody takes it for a fossil. Those stay the color of bone.
- **Three per species,** by the owner's rules of 28.12.2026, after he got more than 19 skulls just by flying around:
  - Copper: pictures for half of the places on the page, rounded up (`Moment.of`).
  - Silver: copper, its egg held or one fed by hand, and one raised.
  - Gold: silver, all pictures, bred, and its fossil with its trophy.
  - A species without young (`offspring()` is null) needs no raising and no breeding.
  - Being close or watching opens the page as before and counts for no skull.
- No amber statue, decided by the owner.
- **A few special ones made by hand** for the big moments: the first stolen egg, the first ride, the last Hunt, a full museum.
- As an item it has a flat icon: the base with the trophy of that species on it.
- The compendium hands out each one once. It is only there to show, nothing needs it. When it is broken it drops.
- A shelf full of them must stay cheap: worked out once like the skeletons (`FigureMesh`), without the smallest cubes, and not drawn from far away.

**Built,** without the special ones:

- **`SkullFigure`** makes one out of the bone `head` of the skeleton of each species, once for all three metals. A new animal has its skulls by itself.
- **What is special about one** is in `assets/dinomod/metal_skulls/<species>.json`: how far the jaw is open (`gape`, 18 otherwise), how far it is turned to the front (`side`, 26), how far it is lifted (`rise`), whether it is the `whole` skeleton, and which bones may reach over the edge (`over`). 22 of 59 have such a file.
- **The base** is a normal block model, so it costs nothing. The page remembers in `taken` which skulls are out of the book.
- **Cost:** sides that look away or are smaller than a pixel are left out. 60 of them take 0.4 ms in each frame. They are drawn up to 48 blocks away, and the sign up to 10.

## Amber

- Found in the ground, seldom, best where there once were forests. It can have something inside: nothing, a small insect, or the [Amber Deinocroton](ANIMALS.md#items) for mutations.
- **What needs it:** computer, projector, [pods and their terminal](PODS.md), redstone and smart incubator, cloning machine.
- The basics never do: saddles, thermometer, fences, the first eggs.

**Built,** all numbers are first values:

| | |
|---|---|
| Ore | Veins of up to 4, from -16 to 80, most at 32. One vein in every second chunk, and 4 more in each one with the biome tag `dinomod:has_much_amber` |
| Inside | Nothing 75, insect 15, Amber Deinocroton 10, in the loot table `dinomod:amber` |
| Amber Deinocroton | One parent gets it, and the chance of a mutation is doubled until their next young ones. `breeding.mutations` in the config counts on top |
| Tag for recipes | `dinomod:amber`: a plain piece or one with an insect, never the tick |

It is added to every biome of the Overworld by code (`AmberOre`), so it is also in those of other mods.

## The book as it is built

**A new animal gets its page by itself.** What it shows comes from the species:

| On the page | From |
|---|---|
| Loves | Item tag `<species>_favorites` |
| Egg, young | `EggTraits`, `Mammal`, `HandTaming` |
| Strength, size, saddle | The animal itself, grown and without points |
| Land behind it, "Lives in" | Biomes of its spawn rule, see `Habitat`. When the most common one is not the right picture, the rule says `"home": "bone_desert"` |
| Dig sites | The loot tables `archaeology/fossil_<land>` |
| Trophy | Item tags `dinomod:trophies/<teeth, claws, curious, horns>`, in the order of the book. The item is named `<species>_...` |
| What is worth watching | `Moment`: up to six for each species, by its animations and abilities. Only what it can be seen doing without a rider, or gold could not be reached: a leap needs the entity tag `dinomod:leaps_by_itself`, and the tiny ones never sleep |
| Skulls, sketches, shapes | Made out of the icon of its fossil or trophy, see `IconArt` |
| Colors | Its `ColorPalette`: that of the body, and that of the region with the most different ones, see `Coat` |

Only this is text, in `en_us.json`: `compendium.dinomod.<species>.kind` (at most 38 letters), `.fact.1` and `.fact.2` (72 each), and `.fact.3`, which shows when one points at the others. Where each fact comes from is in `Blockbench-models/compendium previews/facts.md`.

**Goals and stages** are files in `data/dinomod/compendium`. The title and the hint of a goal are `goal.dinomod.<file>` and `.hint`.

| Field of a goal | |
|---|---|
| `stage` | 1 to 5, or 0 for the last place in every stage |
| `order` | The lowest come first |
| `animal` or `item` | Its picture |
| `needs` | What it only makes sense after |
| `done` | When it is over. Without it, it is about the next skull |

What `needs`, `done` and the `reached` of a stage can ask is in `Requirement`: `advancement`, `item` (ever made, picked up or used), `step`, `moment`, `ridden`, `skull`, `herd`, and `all` or `any` of others. The game remembers all of it anyway, so it works in old worlds.

**How it notices something:**

- `Observer` looks around each player once a second, only close by and only for what would be new to him. Who knows everybody costs next to nothing.
- Eggs, fossils and trophies come from vanilla's own signal that a slot has changed, so nobody searches inventories.
- Feeding, growing up and breeding say so themselves.
- Watching goes on as before, as a hint of what can be photographed. A picture counts as watching too, also from far away.

**Drawing:** `Portraits` draws each animal once into a texture and keeps it until resources reload or the scale changes. New ones get 6 ms in a frame, so the book opens at once. Only the one on the page is alive. It is normal screen drawing without shaders of its own. The book has a scale of its own, a whole number, so that it fits into every window.

## The camera as it is built

- **One picture, one place:** of everything the animal does in it, the first that has none yet. The page keeps these in `photos`, apart from what was only watched, and only they count for skulls. Pictures from before that are still on the computer of the player do not count until he takes them again.
- **`Photographer` on the server** decides who is in the picture: whose middle is in the frame, who fills at least an eighth of it, and whom nothing hides. The player only sends how far he has zoomed. Four times a second it tells him who that would be, and only when that changes. Players without a camera at their eye cost nothing.
- **`Viewfinder`** takes the picture when the world is drawn and nothing else is yet (`GameRenderer.renderLevel`), so shaders are in it, and hands and bars are not.
- **`Pictures`** keeps them as PNG with 384 x 216, a little more than planned, so that they are sharp at scale 4 as well. The folder has an id in its name that the server makes out of the world and the player. So a new world with an old name starts empty.
- **Not built:** moments of their own for some species, male and female together, and throwing a picture away.

## The computer as it is built

- **`ComputerBlock`** has four parts. The lower left one draws all of the metal and the one above everything that shines, because in vanilla only a whole block can shine in the dark. Shape and texture come out of `computer_block_files.py`.
- **`ComputerScreen`** is another screen for the same data as the book. `Glass` has the parts it is drawn with, `ListPages`, `ComputerAnimalPage`, `MinePage` and `FamilyPage` are its tabs. No shaders of its own.
- **Whom a player owns** is in `OwnedDinosaurs`, in a file of its own. Each tame animal says every 10 seconds what it is like, and at once when it is tamed, dies or belongs to somebody else. Remains that somebody picks up take one out as well. It is built on `Member`, which the herd, the antenna and the paddock use for their lists.
- **The line of an animal** is an `Origin`: its parents and theirs as `Relative`, which of its points and colors are from the father, and what is new. The egg gets it from both parents when it is made, and hands it to the animal. Its remains have it too. Older generations are cut off, so it never grows.
- **`Families`** puts a tree together when somebody looks at it. Those that still live there are shown as they are now, all others as their young ones remember them.
- **Not saved:** eggs in places that are not loaded, and lines of wild animals.

## Order

1. Book with pages, goals, trophies and fossils. **Done**
2. Amber. **Done**
3. Camera and album. **Done**
4. Statues: the skulls are **done**, the special ones come last
5. Hologram: **done**
6. Computer: **done**
