# Taming by egg

**Status:** decided in outline. [Growing](GROWING.md), [hunger](#hunger) and [hatching](EGGS.md) are built, and so are [wild nests](SPAWNING.md#in-the-world) with parents who guard them. Next comes the [hunt for the thief](#the-hunt-for-the-thief). Until that works, knocking out still tames most species, so the mod stays playable. The Pulmonoscorpius and the Compsognathus only come from eggs: they have 0 for their meals (`Taming.isPossible`). Mammals lay none, and their young are won over [by hand](PROGRESSION.md#hand-feeding), which is built.

Find a nest, steal an egg, hatch it, raise the baby. Knocking out no longer tames anyone. It becomes a tool for the theft.

## Decided by the owner

- Knockout taming goes away completely.
- Dinosaurs are male or female. The stat window shows it later, and breeding needs one of each.
- A nest has at least one pair. For herd animals there are a few more, of different ages.
- Dinosaurs also live in the wild without a nest. Herd animals then usually come as a herd.
- Wild babies of species that lay eggs cannot be taken. Those of mammals can, because there is no egg to steal: they are [fed by hand](PROGRESSION.md#hand-feeding). Grown mammals are never tamed. Their own young are born by [pregnancy](../README.md#pregnancy).
- Parents hunt an egg thief very far, without a short leash. Stealing has to be dangerous.
- Neglected babies can die for good. Neglected adults starve too, and can die of it.
- Starving ones look thin and pale, with ribs and hip bones showing. The look is approved from a preview.
- Vanilla's farm animals and fish are gone from the Overworld, and [prehistoric ones](../README.md#small-animals) have taken their place. They trust you at any age, after 2 to 5 meals from your hand, a firefly after one. The [tiny ones](../README.md#critters) then stay where you won them over, instead of following you.

## Nests

- Rare, but not equally rare: Utahraptor and Triceratops are easier to find than the Tyrannosaurus.
- Tracks, eggshells and bones around it, and parents carrying food home, make it a search instead of luck.
- Up to 3 eggs, each the child of two dinosaurs from that herd. A player carries one at a time.
- One parent guards while the other hunts, then they switch. That is the moment to sneak in.
- **Compsognathus: the whole swarm hunts the thief,** at any health, and not only the parents. Without an egg they only dare to attack somebody who is nearly dead (`Stealing.dares`), and run from whoever hits them, so the hunt has to come first.
- **Dodo: nobody hunts the thief.** The whole family only comes and stares at him (`NestDefence`). He is also the one that trusts you at any age: 3 seeds by hand.
- In a herd only the parents hunt the thief. The others close ranks around the young. A Triceratops takes about 27 full arrows to knock out, so nobody can put a whole herd to sleep.
- Parents left alive lay again: every few minutes there is a chance for a new egg. Lost members come back slowly, but a nest never grows past its first size. Sizes, numbers and how it works are in [SPAWNING.md](SPAWNING.md#nests).
- Placed when the world is made, with distance between them. That keeps them out of the limit for animals.
- Pteranodons nest on cliffs. Mammals have no eggs and are tamed by [hand feeding](PROGRESSION.md#hand-feeding). So is the Ichthyosaurus, under water, and there the grown ones only watch. The mother of an Elasmosaurus calf does not. The Dunkleosteus nests on the bottom of the sea, and only his [egg](EGGS.md#under-water) makes a tame one. The pups of a Megalodon and of a Mosasaurus live alone at the coast and are fed by hand, until their mother comes back.
- **Archelon: nobody guards the nest in the morning.** She [buries her eggs in a beach](../README.md#a-night-on-the-beach) at night and goes back into the sea. Finding the track is the hard part. She only defends the nest while she is still there.

## The hunt for the thief

- The parent knows who has the egg and follows the trail, not only what it sees.
- **It must not end at the edge of the loaded world**, or a fast mount always wins. When the parent is no longer loaded, remember where and when. Later it comes back behind the thief, out of sight, no sooner than it could have run there.
- Vanilla paths only reach as far as `FOLLOW_RANGE`. Go in stages, like `FleeGoal` does.
- It ends when the egg is back or broken, when the parent is knocked out or dead, or when it finds no trail for several minutes. Crossing water breaks the trail, but not for a Spinosaurus or a Deinosuchus.
- Then it walks home. If its nest is far away, it may do so unloaded.
- Decide whether it also hunts a thief who logs out or leaves the dimension. Suggestion: it waits a few minutes, then goes home.

## Hatching

Planned in [EGGS.md](EGGS.md): warmth, moisture, how long it takes, and the setups from a campfire to the smart incubator.

## Hunger

Built, see [food in the README](../README.md#food). Decided by the owner:

- A bar like stamina. Meat eaters fill up a lot per hunt, plant eaters have to graze all the time.
- With an empty stomach a tame one dies after about one more hour, at any age. Wild ones never starve.
- With an empty stomach the young grow at half the speed.
- Grazing turns grass to dirt, and hungry ones come for food on the ground.
- Plant eaters graze until they are full, then rest until they are hungry again.
- Wild hunters [hunt](../README.md#hunting) when they are hungry, also tame dinosaurs, and leave players alone when they are full.

For the look of starving ones there is one value from 0 (full) to 1 (starving), `DinosaurEntity.hunger()`. Clients know it. Wild ones never get past 0.75.

Still to come:

- The thin look. It needs a width per bone, see [GROWING.md](GROWING.md#shape).

## Babies

- Needs warmth, food and protection, most of all in the first stage.
- Cold and hunger show in how it moves: it shivers, hangs its head and whimpers. Wounds only come with lost health.
- The Repenomamus steals eggs and attacks babies.

## Male and female

- Every dinosaur is one or the other from the start. Its inventory, the lists and eggs show it.
- **Visible from outside: built** (`Sexes`), for nearly every species, see the [README](../README.md#males-and-females). A species says for each sex which bones it does not have, how big others are, how big, strong and fast it is, and how it attacks.
- For breeding, ask `isFemale()`.
- Known at hatching, or before that in the incubator.

## Stats

Built, see [levels in the README](../README.md#levels). The plan is in [STATS.md](STATS.md).

- Health, damage, speed, stamina, torpor and more. They work on top of the base values, and so does growing.
- Eggs from the wild roll them at random. Bred babies take each one from either parent.

## Breeding and mutations

Breed mode, eggs, colors and mutations are built, see [breeding in the README](../README.md#breeding). Still missing is the Amber Deinocroton.

- **Breed mode**, like in ARK, decided by the owner: a button turns it on and off for each dinosaur. A pair needs no special food, it only must not be hungry.
- Mammals, the Ichthyosaurus, the Elasmosaurus, the Megalodon and the Mosasaurus get pregnant while it is on, instead of laying eggs.
- **Break:** as long as her egg takes to hatch, 30 to 60 minutes. It is the only brake against egg farms. He needs none.
- **Colors:** each region comes from one of the two parents at random.
- **Mutations:** a chance of 5% that one region gets a color its species never has there in the wild. Colors that look nearly like a wild one are left out (`ColorPalette.strangeColors`). The Amber Deinocroton (see [ANIMALS.md](ANIMALS.md#items)) will raise it to about 10%. Only one region per baby, so a completely black Tyrannosaurus takes generations.
- **A mutation also gives a level,** decided by the owner, see [STATS.md](STATS.md#breeding). Only a limited number per bloodline, or it ends in mass breeding like in ARK.
- Mutations only come from breeding. Wild eggs stay useful for fresh stats.
- Violet and pink appear in no species in the wild so far. Keep it that way in new palettes, so at least those two always mean a mutation.

## Order

1. [Growing](GROWING.md)
2. Eggs, hatching and the needs of babies
3. Nests, parents and theft. **Then remove knockout taming**, with its meals and progress bar
4. Dinosaurs and herds without a nest, and the limit for animals
5. Stats, the stat window, and how babies inherit them, together with breeding, colors and mutations. **Done**
