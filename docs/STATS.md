# Levels and stats

**Status:** planned with the owner on 27.12.2026. Nothing is built yet. Health, damage, speed, stamina, food and torpor exist as fixed values per species. Eggs that were cared for give up to 10% more, see [EGGS.md](EGGS.md#health-and-bonus).

Every dinosaur is one of a kind: born with its own strengths, trained by its owner, and bred over generations. Players have no level, they have the [compendium](COMPENDIUM.md).

## Decided by the owner

- Dinosaurs have levels and stats, like in ARK.
- Wild ones have a level from **1 to 100**. Its points go into the stats by themselves, at random.
- Tame ones gain levels, and the player chooses what gets better.
- **A baby is born at level 1 with the stats of its parents,** a mix of both. His example: the father is a wild level 100 with 40 points in health, the mother has 40 in attack. Their baby can have 40 in health and 40 in attack, and is still level 1.
- **One level is one point.** Level 1 starts with one point, on top of what it was born with.
- **A mutation gives a level.** The baby starts at level 2 with it, and has 2 points instead of 1.
- Weight like in ARK does not fit, unless it opens more slots in the inventory.

Everything else here is a suggestion, and every number a first value to tune by playing.

## The stats

| Stat | One point gives | From |
|---|---|---|
| Health | +3% | Owner |
| Attack | +2% | Owner |
| Stamina | +3% | Owner |
| Speed | +0.5%, on land, in water and in the air | Owner |
| Carrying | One more row in the inventory for every 10 points, 6 rows at most | Owner's idea, instead of weight |
| Food | +3%, so it is hungry less often | Suggestion |
| Torpor | +3%, so it takes more arrows to knock it out | Suggestion |
| Recovery | +3% faster healing, and stamina comes back faster | Suggestion |
| Work | +2% faster at the [antenna](PROGRESSION.md#work-antenna), and a bigger bag | Suggestion |

- **A species only rolls stats it can use.** Who knows no job has no Work, and who has no inventory no Carrying.
- **Points only add to the values of today.** So nobody gets weaker, also not in old worlds, and a level 1 is about as strong as everybody is now.
- With 9 stats a wild level 100 has about 11 points in each: about 33% more health and 22% more attack. A rare one has 20 or more in the same stat, and that is the one to look for.
- **Speed stays small.** The Quetzalcoatlus dives with 40 blocks per second already, and the world has to load in front of him.
- A Compsognathus of level 100 must not beat a Tyrannosaurus of level 1. The species counts more than the level.

## Wild ones

- High levels are rare: about half are below 30, and 1 in 20 is above 80.
- Both parents of a nest have a level, and their eggs come from them. So the nest of a strong pair is worth more, and harder to rob.
- One can see the level before trying: through a spyglass, or with the [camera](COMPENDIUM.md#camera).
- **For a wild one the level says how strong it was born, for a tame one how far it is trained.** So whoever hatches from a wild egg or is won over by hand keeps its points and starts at level 1 like a bred one.

## Training

- Levels come from what the animal does with its owner: fighting, travelling with him, working. Never from standing around.
- Up to level 50.
- The points are given out on its inventory screen, next to the bars that are there already.
- **Trained levels are not inherited,** only what it was born with. So raising one animal and breeding a line are both worth it.
- A baby gains levels once it is a juvenile.

## Breeding

- Every stat comes from one of the parents, with the points that one was born with. This was decided before, see [TAMING.md](TAMING.md#stats).
- So the best baby takes the best stat of each parent.
- **The point of a mutation is born, so it is inherited,** and that is how a line gets higher than anything in the wild. The one everybody has at level 1 is not, or every generation would get stronger by itself.
- **The screen shows both apart:** the points it was born with, for breeding, and its level. A level 1 out of strong parents may be stronger than a wild level 100, and one has to see why.
- The colors of a mutation are built, with a chance of 5%, or about 10% with the Amber Deinocroton. Suggestion: one roll for both. Who gets a strange color also gets the level, so that one sees it.
- Cloned ones come back with the points they were born with. What they were trained is gone.

## How to build it

- One record with two numbers per stat, born and trained, and the level, saved with the dinosaur, its egg and its `Remains`.
- `Growth` and the bonus of the egg already work with modifiers on the attributes, and the points do the same with an id of their own. `Stamina.max()`, torpor and food ask the record.
- No checks for a species in shared classes: `DinosaurSpecies` says which stats somebody has.
- Old worlds: a tame one without the record gets level 1, a wild one rolls.

## Open

- Whether the player chooses where the points of level 1 and of a mutation go, or they are rolled. Suggestion: he chooses that of the level, and the mutation is rolled.
- How many mutations a line can collect. Without a limit it ends in mass breeding like in ARK. Suggestion: 20.
- Whether the bonus of the egg stays 10%, or turns into levels.
