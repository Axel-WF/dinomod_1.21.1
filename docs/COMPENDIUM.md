# Compendium

**Status:** planned with the owner on 27.12.2026. Nothing is built yet.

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

It starts as a black shape with "???". Each step shows more:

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
| Costs | A book and something small from the first day | Amber, redstone, glass, iron |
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

## Statues

Called statues here, because the teeth, horns and claws in [LOOT.md](LOOT.md#what-each-one-drops) already are the trophies.

- One block, on a base with a small brass sign: the name of the animal and of the player who earned it.
- **The problem:** a Megalodon is 25 blocks long. Shrunk to one block his fins are thinner than a pixel, and the whole thing flickers.
- **So it is the skull,** the owner's idea: big eye holes, teeth and horns stay readable, and it has one color anyway. All 58 skeleton models have a bone `head`, so nobody has to make 58 new models. The Megalodon gets his jaws.
- **In metal,** so that nobody takes it for a fossil. Those stay the color of bone.
- **Three per species:** a [page](#a-page) has six steps, so copper comes after two of them, silver after four and gold after all six.
- No amber statue, decided by the owner.
- **A few special ones made by hand** for the big moments: the first stolen egg, the first ride, the last Hunt, a full museum.
- As an item it has a flat icon: the base with the trophy of that species on it.
- The compendium hands out each one once. It is only there to show, nothing needs it. When it is broken it drops.
- A shelf full of them must stay cheap: worked out once like the skeletons (`FigureMesh`), without the smallest cubes, and not drawn from far away.

## Amber

- Found in the ground, seldom, best where there once were forests. It can have something inside: nothing, a small insect, or the [Amber Deinocroton](ANIMALS.md#items) for mutations.
- **What needs it:** camera, computer, projector, redstone and smart incubator, cloning machine.
- The basics never do: saddles, thermometer, fences, the first eggs.
- Amber as a block and as glass would be nice for building.

## Order

1. Book with pages, goals, trophies and fossils
2. Amber
3. Camera and album
4. Statues, the special ones last
5. Hologram
6. Computer
