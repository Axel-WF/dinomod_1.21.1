# Levels and stats

**Status:** planned with the owner on 27.12.2026, and built. How it works for the player is in the [README](../README.md#levels). Every number is a first value to tune by playing. Not built: how a nature shows in the behavior, and everything that waits for the [compendium](COMPENDIUM.md), the cloning machine and amber.

Every dinosaur is one of a kind: born with its own strengths, trained by its owner, and bred over generations. Players have no level, they have the [compendium](COMPENDIUM.md).

## Decided by the owner

- Dinosaurs have levels and stats, like in ARK.
- Wild ones have a level from **1 to 100**. Its points go into the stats by themselves, at random.
- Tame ones gain levels, and the player chooses what gets better.
- **A baby has the stats of its parents,** a mix of both. His example: the father is a wild level 100 with 40 points in health, the mother has 40 in attack. Their baby can have 40 in health and 40 in attack.
- **The level is the sum of all points,** as in ARK. So a baby can be born with a high one, also above 100.
- **A mutation gives a level,** and with it a point.
- **Three limits:** 100 points per stat from birth, **50 levels** of training, and **30 mutations** in a line. So nobody grows without end.
- **Levels cost experience like those of a player** in vanilla, and the higher the level of the animal, the harder it gets.
- A player may give an animal his own experience, for example with bottles o' enchanting.
- What an animal is best at gives it a **[nature](#natures)** with a name, like Violent for attack and Glutton for food.
- Weight like in ARK does not fit, unless it opens more slots in the inventory.

Everything else here is a suggestion, and every number a first value to tune by playing.

## The stats

| Stat | One point gives | From |
|---|---|---|
| Health | +2% | Owner |
| Attack | +1.5% | Owner |
| Stamina | +2% | Owner |
| Speed | +0.25%, on land, in water and in the air | Owner |
| Carrying | One more row in the inventory for every 10 points, 6 rows at most | Owner's idea, instead of weight |
| Food | +2%, so it is hungry less often | Suggestion |
| Torpor | +2%, so it takes more arrows to knock it out | Suggestion |
| Recovery | +2% faster healing, and stamina comes back faster | Suggestion |
| Work | +1% faster at the [antenna](PROGRESSION.md#work-antenna), and a bigger bag | Suggestion |

- **A species only rolls stats it can use.** Who knows no job has no Work, and who has no inventory no Carrying.
- **Points only add to the values of today.** So nobody gets weaker, also not in old worlds, and a level 1 is about as strong as everybody is now.
- With 9 stats a wild level 100 has about 11 points in each: about 22% more health and 17% more attack. Some have 40 in the same stat, and those are the ones to look for, see [talents](#wild-ones).

### What the limits mean

| Health of a female Tyrannosaurus, 330 without points | Points | Health |
|---|---|---|
| Wild level 100, average | 11 | 403 |
| Good line, half trained | 40 + 25 | 759 |
| Very good line, all levels in health, 10 mutations | 60 + 50 + 10 | 1024, the limit of Minecraft |
| The end of the road | 100 + 50 + 30 | 1024, the limit of Minecraft |

- Everything at once is impossible: 50 levels and 30 mutations are shared by all stats, only the 100 from birth count for each.
- Vanilla allows no more than 1024 health. A Brachiosaurus starts with 420, so he gets there with 72 points. That is fine as it is.
- These numbers have to fit the Great Hunt, which is made for bred animals.

- **Speed stays small.** The Quetzalcoatlus dives with 40 blocks per second already, and the world has to load in front of him.
- A Compsognathus of level 100 must not beat a Tyrannosaurus of level 1. The species counts more than the level.

## Wild ones

- High levels are rare: about half are below 30, and 1 in 20 is above 80.
- **Uneven dice:** dealt out evenly the 100 points of a wild one would never give 40 in one stat (none in 200 000), and all would be alike. So each one first rolls which stats it is lucky with (a Dirichlet roll with 2 for every stat), and then the points. It is not stronger for that, only less even. Of those with level 100 and nine stats then 1 in 28 has 40 or more in some stat, and 1 in 5000 has 60. 80 did not turn up in 200 000. Most species know no job and share the points among eight, and then it is 1 in 15 and 1 in 1500.
- **That has nothing to do with the species.** A Triceratops may be born for attack, and a Utahraptor for health. What a species is good at is in its own values already, and the points are a share of those.
- So the 100 in one stat is a limit on paper. What counts is to find a 45 or 50, and to bring the best of many animals together.
- Both parents of a nest have a level, and their eggs come from them. So the nest of a strong pair is worth more, and harder to rob.
- One can see the level before trying: through a spyglass, or with the [camera](COMPENDIUM.md#camera).
- Whoever is won over by hand keeps its points and its level.

## Natures

A name for what an animal was born to be. The owner's idea, and he approved these names.

| Best at | Nature |
|---|---|
| Health | Tough |
| Attack | Violent |
| Stamina | Tireless |
| Speed | Swift |
| Carrying | Sturdy |
| Food | Glutton |
| Torpor | Stubborn |
| Recovery | Resilient |
| Work | Diligent |
| Nothing in particular | Balanced |

- **It is read from the points,** nothing is saved for it: the name of the best stat from birth, when that has at least 10 points, and a quarter of all points or 40 of them. Otherwise it is Balanced.
- **When several stats are equally best,** the first of them in this order gives the name: attack, health, speed, stamina, recovery, torpor, work, carrying, food. So a baby with 40 in health and 40 in attack is Violent. When it is at least half of its stats, it is Balanced.
- **How many have one:** hardly any wild one below level 30, and about 1 in 3 of all of them. Of those with level 100 it is 2 in 3, and Violent is 1 in 11. With a job there is a ninth stat to share with, and then it is a bit more than half, and 1 in 16.
- Bred ones get theirs the same way, out of what they inherited.
- **One sees it from afar,** next to the level: "Violent Triceratops, level 87". So one knows whose nest is worth robbing, and finds out the exact points after hatching.
- It only is a name and gives nothing on top. Later it could show in how they behave: a violent one warns for a shorter time, a glutton begs for food.

## Training

- Levels come from what the animal does with its owner: fighting, travelling with him, working. Never from standing around.
- **What a level costs:** as much as that level of a player, counted from its first trained one, times `1 + level at birth / 100`. Vanilla's own numbers would make everybody above 100 hopeless, because there one level alone costs over 700.

| Born with level | All 50 levels |
|---|---|
| 1 | about 5400 |
| 50 | about 8000 |
| 100 | about 10 700 |
| 200 | about 16 000 |
| 300 | about 21 400 |

- An ordinary monster gives 5, so even the first row is over 1000 of them: bigger prey and work have to give more.
- **What gives how much,** first values:

| What | Experience | Until all 50 levels, born with 1 |
|---|---|---|
| Prey | A quarter of its health, and up to twice that for a dinosaur of level 100. 5 for a zombie, about 50 for a wild Triceratops | About 75 Triceratops of ordinary levels |
| Travelling with a rider | 1 for every 4 seconds, whenever it gets 64 blocks away from the last 8 places | 6 hours |
| Work | 1 for every 20 seconds, 3 for one task at most | 30 hours |
| A bottle o' enchanting | 3 to 11, as when it is thrown | About 770 bottles |

- **No farms:** nothing for young ones, for what is tame or was bred, for players and golems, and a fifth for mobs from a spawner. After 20 monsters in a row within 16 blocks each further one gives less, and after 40 nothing. It forgets one of them every 30 seconds, and everything in a new place. Dinosaurs always count in full.
- What it kills itself gives experience to it, and the player loses none of his own.
- The level on the screen is always the sum: born, mutated and trained. On paper that ends at 980, 100 in each of 9 stats, 30 mutations and 50 trained. A very good line gets to about 300.
- The points are given out on its inventory screen, next to the bars that are there already.
- **Trained levels are not inherited,** only what it was born with. So raising one animal and breeding a line are both worth it.
- A baby gains levels once it is a juvenile.

## Breeding

- Every stat comes from one of the parents, with the points that one was born with. This was decided before, see [TAMING.md](TAMING.md#stats).
- So the best baby takes the best stat of each parent.
- **The point of a mutation is inherited,** and that is how a line gets higher than anything in the wild.
- **The screen shows them apart:** born and mutated points, which count for breeding, and trained ones, which do not.
- **At most 30 mutations.** A mutated point stays with its stat: whoever inherits the stat inherits it. When both parents bring more than 30 together, the rest is lost, and at 30 no new ones come.
- 30 are far away: with a chance of 5% about 600 babies, with amber about 300, and not every one passes it on. Good for an endgame, but watch it while playing. If nobody gets past 5, raise the chance, not the limit.
- The colors of a mutation are built, with a chance of 5%, or about 10% with the Amber Deinocroton. Suggestion: one roll for both. Who gets a strange color also gets the level, so that one sees it.
- Cloned ones come back with the points they were born with. What they were trained is gone.

## How to build it

- `Talents` is the record of the born and the mutated points. The dinosaur, its egg and its `Remains` save it. `Levels` has the trained ones and the experience on top of that, and belongs to one dinosaur.
- An egg without `Talents`, from a command or an old world, gets them when it hatches, as the child of two wild ones. In a wild nest it gets those of its parents as soon as they are there.
- Clients only know level, nature and points in speed, because the game of a rider moves whoever flies or dives. The rest comes with the inventory.
- Insects and whoever is hardly bigger have none of this. They have no torpor, hunger or orders either, and there are hundreds of them.
- `Growth` and the bonus of the egg already work with modifiers on the attributes, and the points do the same with an id of their own. `Stamina.max()`, torpor and food ask the record.
- No checks for a species in shared classes: `DinosaurSpecies` says which stats somebody has.
- Old worlds: a tame one without the record gets level 1, a wild one rolls.

## Open

- Decided for now: the point of a mutation is rolled, and the bonus of the egg stays 10%.
- How giving experience feels: with bottles alone 50 levels take about 770 of them. The button for a level of the player is there for that.
