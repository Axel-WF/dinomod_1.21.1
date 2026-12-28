# Growing dinosaurs

**Status:** size, strength, speed and the shapes of every species work, with `/dinomod growth set`, every stage behaves its age, and they grow up by themselves. Babies hatch from [eggs](EGGS.md) or are [born](../README.md#pregnancy), and young mammals also live in the wild.

Babies like in ARK: a big head on a small body, slowly growing into the full animal. How to get one is in [TAMING.md](TAMING.md). That builds on this, so this comes first.

## What the player sees

- A newborn is small, with a big head, big eyes, short legs and a short tail.
- It grows a little all the time, without jumps, until it looks exactly like an adult today.
- It keeps its colors for life.
- It needs protection. It never teleports to its owner, and it is too young for a [herd](../README.md#your-herd), where that can happen.
- A neglected baby loses health and can die for good, slowly and with clear signs. Its [wounds](../README.md#wounds) already show lost health, because it wears the skin of an adult. [Hunger](../README.md#food) works, cold comes with hatching, see [TAMING.md](TAMING.md#babies).

| Stage | Grown | What it can do |
|---|---|---|
| Baby | 0 to 10% | Follows its owner, runs from danger, cannot fight |
| Juvenile | 10 to 50% | Bites weakly when it or its owner is attacked |
| Adolescent | 50 to 100% | Saddle, riding, flying, hunting |
| Adult | 100% | Full strength, breaks trees, breeds |

The stages only decide what it can do. Size, shape and strength change smoothly.

## Numbers

All of them are first values, to tune by eye and by playing.

| Species | Time to grow | Newborn | 50% | Adult |
|---|---|---|---|---|
| Brachiosaurus | 3 hours | 4.0 blocks | 16.8 | 33.2 |
| Tyrannosaurus | 2 hours | 5.2 blocks | 13.6 | 22.6 |
| Spinosaurus | 2 hours | 6.4 | 16.4 | 27.0 |
| Deinosuchus | 2 hours | 2.0 | 12.0 | 24.2 |
| Triceratops | 2 hours | 3.8 | 10.2 | 17.8 |
| Ankylosaurus | 2 hours | 3.5 | 9.0 | 15.1 |
| Stegosaurus | 2 hours | 3.8 | 10.0 | 16.9 |
| Mammoth | 2 hours | 2.4 | 6.2 | 10.9 |
| Megaloceros, a stag | 1 and a quarter hours | 1.1 | 2.6 | 4.7 |
| Allosaurus | 1 and a half hours | 3.9 | 10.1 | 16.7 |
| Utahraptor | 45 minutes | 1.9 | 5.1 | 8.5 |
| Pachycephalosaurus, a male | 45 minutes | 2.0 | 5.2 | 8.5 |
| Parasaurolophus | 45 minutes | 2.3 | 5.9 | 10.0 |
| Argentavis, standing | 1 and a quarter hours | 1.0 | 2.3 | 3.5 |
| Quetzalcoatlus, height | 1 hour and 40 minutes | 1.7 | 6.0 | 10.4 |
| Smilodon | 1 hour | 1.0 | 2.8 | 4.6 |
| Doedicurus | 45 minutes | 1.7 | 2.8 | 4.0 |
| Chimerarachne | 45 minutes | 1.1 | 3.1 | 5.2 |
| Pulmonoscorpius | 45 minutes | 1.0 | 2.5 | 4.1 |
| Compsognathus | 30 minutes | 0.5 | 1.2 | 2.0 |
| Pteranodon, standing | 45 minutes | 1.7 | 4.2 | 6.4 |
| Megalodon | 2 hours | about 3 | about 14 | 25.0 |
| Mosasaurus | 2 hours | 2.4 | about 14 | 24.9 |
| Elasmosaurus | 1 hour 40 minutes | 2.1 | about 10 | 19.7 |
| Dunkleosteus | 1 and a half hours | 2.0 | 5.3 | 8.5 |
| Ichthyosaurus | 1 hour | 1.4 | 3.6 | 5.7 |
| Archelon | 1 and a half hours | 1.5 | 5.6 | 9.7 |

These are the lengths of the bigger sex. The other one is [a bit smaller](../README.md#males-and-females).

- **Size:** 25% of the adult at birth, then in a straight line to 100%. A species can start smaller (`newbornSize`), like the Brachiosaurus with 14%, the Quetzalcoatlus with 16%, the Archelon with 15% and the Deinosuchus with 10%.
- **Health, damage and most torpor:** 10% at birth, then in a straight line. A newborn Tyrannosaurus has 22 health.
- **Time to grow:** `growthMinutes` in `DinosaurSpecies.load`.
- **Server setting:** the game rule `dinomodGrowthSpeed`, in percent. 100 is normal, 0 stops growing.
- It only grows while its chunk is loaded, like vanilla animals.

### Shape of a newborn

Big head and eyes, short neck, legs and tail, and hardly any crest, horns or sail. The numbers of every species, how to choose them for a new one and how to check them are in [BABY_GUIDE.md](BABY_GUIDE.md).

## How it works

### New classes

| Class | Job |
|---|---|
| `entity/Growth` | How far one dinosaur has grown, and its size and strength. Same pattern as `Torpor` and `Stamina`. `tick` makes it grow |
| `entity/GrowthStage` | The four stages. `Growth.hasReached` says whether it is old enough for something |
| `animation/NewbornShape` | The shape of a newborn of one species. Comes from the last argument of `DinosaurSpecies.load` |
| `animation/Proportions` | Turns the grown share into a size per bone, and keeps feet and head where they belong |

### Time

- `Growth` holds the grown share from 0 to 1 and saves it as `Grown`. **Without that tag it is an adult**, so dinosaurs in existing worlds stay as they are.
- It stores the share, not the remaining time. Changing the game rule never makes anyone younger.
- **Do not use vanilla's age for growing.** Its clients only know baby or not, and it would be a second truth. Override `isBaby()` (share below 1), `setBaby(baby)` (sets it to 0 or 1), and `getAgeScale()` (always 1, or vanilla halves the box and the shadow again). Vanilla's age stays free for the breeding pause.
- `AgeableMob.finalizeSpawn` turns some animals of a natural group into babies with `setAge`. Pass a group with `new AgeableMobGroupData(false)`, so that only nests and herds decide this.
- `getBreedOffspring` returns a new dinosaur of the same type, once in `DinosaurEntity` for all species. Then a spawn egg used on an adult gives a baby, like for cows.
- `load` has to run before those of torpor, stamina and food, because they clamp to the maximum.
- The game rule needs two small `@Invoker` mixins (`GameRules.register` and `IntegerValue.create`). Both are not public, and Architectury has nothing for it.

### Size and strength

- `Growth` puts transient modifiers on the attributes. They are not saved, but set again from the share. The points of its [level](STATS.md) come before them, as shares of the base values, so both work together.

| Value | Factor |
|---|---|
| `SCALE` | 0.25 to 1, or from `newbornSize`. Model, hitboxes, reach, camera, seat and shadow follow already |
| `MAX_HEALTH`, `ATTACK_DAMAGE`, `ATTACK_KNOCKBACK`, `KNOCKBACK_RESISTANCE` | 0.1 to 1 |
| `MOVEMENT_SPEED` | Fourth root of scale times leg size |
| `STEP_HEIGHT` | Scale, but never under 1 block, or it could not follow anyone uphill |
| `SAFE_FALL_DISTANCE` | Leave it. Small animals fall well |
| `Torpor.max()`, `Stamina.max()` | 0.1 to 1, and 0.5 to 1 |
| Speed in `Flight` and `Dive` | Square root of the scale (`FreeMotion.at`). These are fixed numbers, not attributes |

- **Why the fourth root:** animals of the same shape run as fast as the square root of their leg length, and the ground speed here is the attribute squared. A newborn Tyrannosaurus runs 4.5 blocks per second with quick little steps, the adult 10.
- **Following:** a player walks 4.3 blocks per second, and a newborn Triceratops only runs 3.4. Babies follow at 4.6 or more, with `speedModifierFor`.
- **Health:** keep the share, not the points, whenever the maximum changes. Not while loading.
- **Steps:** change everything in steps of 0.1%. That is 7 seconds and a quarter of a pixel for the big ones, so nobody sees it. Send the share with the same steps.
- **Walls:** vanilla only pushes growing animals out of walls up to 4 blocks high. Before each step, check whether the bigger box is free. If not, look for a free place right next to it (`Level.findFreePosition`). **If there is none, it stops growing until it has room**, and the inventory screen says so. With a rider never move it, just wait. The same goes for the air and the water. Asleep, it needs the room to stand up.

### Shape

- `Pose` gets a size per bone, which `clear` sets to 1. `Skeleton.apply` and `DinosaurModel.setupAnim` use it. Vanilla resets the size of model parts by itself, and the saddle copies it from the bone.
- The sizes of a species are **absolute**, compared to the trunk. `Proportions` divides each by the size of the bone it hangs on. So nobody has to calculate how to stop a small neck from shrinking the head.
- Several effects can change the same bone, like growing and the smaller head of a hind. What is lowered into the body, like the sail of a female Spinosaurus, adds up. `Proportions` multiplies their absolute sizes before dividing. Size 0 means that the bone is not there, and nobody can hit it.
- Young ones of both sexes look alike. From `matures` in `Sexes` on they slowly turn into what they are, and what only one of them has starts at 30% of its size (`SexShape`).
- **One number per bone, not three.** A size that differs per axis skews everything that hangs on the bone and turns sideways. A trunk at 80% width skews a neck that looks aside by up to 7°, and arms by up to 15°, even when they cancel the width.
- Thinner bodies, which are only an idea so far, need a second number: a width that is **not** passed on to other bones. It narrows the bone's own cubes and moves the joints on it closer to the middle. Nothing gets skewed, and nobody has to cancel it. For drawing, the cubes need a model part of their own inside the bone. Not part of growing.
- With all sizes at 1 nothing is calculated. Adults run the same code as today.
- Hitboxes: their places follow the bones. Their sizes are measured once per species, so `DinosaurPart.getDimensions` multiplies them by the absolute size of the bone. Refresh them when the share changes, together with the scale.

### Feet and head

Order in `poseForRender`: animation, `Proportions`, `FootPlanter`, tilt. The server does the same without `FootPlanter` in `updateParts`, so hitboxes and seat match.

1. **Feet on the ground.** Shorter legs leave the feet in the air. Lower `body` by the smaller of these two:
   - how much higher the lowest `toe_middle` (and `finger_middle` on four legs) is than with adult legs, in the same pose
   - how high the trunk is above the ground
2. **Head out of the ground.** When the lowest corner of the head ends up under the ground, and deeper than in the adult, turn `neck_lower` and `neck_upper` up until it does not. Not while lying on the side, where that would not lift it.

- The second limit in step 1 makes the lowering fade out by itself when it lies down, falls or gets up. It needs no extra blending. Only fade it out with the swimming weight, because there the water carries it.
- Step 1 needs the leg chain twice per pose, but only while it grows.
- `FootPlanter`: `restingToeHeight` and its reach need the leg size.
- **Steps:** pass `distance / leg size` to `animator.tick`, and the feet do not slide. `Gait` stays as it is.

Checked with the real models and animations, for newborns:

| | Lowered by | Neck turns up by at most |
|---|---|---|
| Tyrannosaurus | 20 to 22 pixels of 106 standing, walking and running, 0 asleep | 24° (`bite_run`, `wake`) |
| Spinosaurus | the same way | 39° (`bite_low`) |
| Utahraptor | 8 to 9 of 43, 0 asleep | 35° (`bite_low`) |
| Pteranodon | the same way | 28° (`bite_run`) |
| Triceratops | 13 to 14 of 72, 2 to 4 asleep | 29° (`uppercut`) |

Those bites are for juveniles and older, whose heads are smaller already. Asleep, the head sinks up to 0.2 blocks into the ground at birth, which is fine.

### Behavior

`DinosaurAction.from` says from which stage on it does something by itself, and `perform` asks it. `animate` ignores the age.

| What | Where | From |
|---|---|---|
| Fighting at all | `DinosaurEntity.canAttack`, which every target goal asks, and that asks `isTimid` | Juvenile. Wild young mammals never do |
| Running from whoever hurts it, also when tame | `hurt` calls `fleeFrom`. A tame one stops after 24 blocks and comes back to its owner. So does a young mammal, but it waits there | Only babies, and wild young mammals |
| Helping mates, and babies that run | `JoinPackGoal` | Adolescent |
| Attacking on sight and hunting | `isWildHunter`, for `AttackOnSightGoal`, `HuntPreyGoal`, `FishGoal`, `SmellPreyGoal` | Adolescent |
| Roar, pounce, charge, take-off | `DinosaurEntity.perform`, `Pouncing.start`, `Charging`, `Flying` | Adolescent |
| Saddle and riding | `Riding.canCarry` | Adolescent |
| Breaking trees | `TreeBreaker.isActive` | Adult |

- The Megalodon, the Mosasaurus, the Ichthyosaurus, the Archelon, the Elasmosaurus, the Dunkleosteus, the Spinosaurus and the Deinosuchus swim from birth.
- Sounds: all go through `play`, `playLocally`, `slap` and the breath in `tick`. They have one factor each for pitch (up to 1.6) and volume (down to 0.4).
- Loot: vanilla gives none for babies because of `isBaby`. That would also be true at 99%, so `shouldDropLoot` and `shouldDropExperience` start at adolescent.
- Damage that does not come from the attribute, like for charging and pouncing, is multiplied with `Growth.strength`.

## Order

1. ✓ **Size and strength:** `Growth`, attributes, saving, sending, and `/dinomod growth set <targets> <percent>`. Now it can be tried without breeding.
2. ✓ **Shape** on the Tyrannosaurus, with feet, head and steps. **Show it to the owner at 0, 10, 50 and 100% before going on.**
3. ✓ **All other species**, and the speeds in `Flight` and `Dive`.
4. ✓ **Behavior** per stage, sounds, following.
5. ✓ **Time:** growing by itself, the game rule, walls.
6. ✓ README.

`baby_test.py` in the tools folder checks steps 1 to 3 for any species, see [BABY_GUIDE.md](BABY_GUIDE.md#checking).

## Checks

- An adult looks and behaves exactly as before, down to the hitboxes. Compare all box positions in the server test before and after.
- An old world loads, and everyone in it is an adult.
- Feet touch the ground at 0, 10, 50 and 100% while standing, walking and running, and the body does while lying down.
- Growing next to walls, under a roof, in a pen that is too small, in water, in the air, while asleep and with a rider.
- Saving and loading keep share, size, health and colors, on Fabric and NeoForge.
- Another player sees the same size.
- A baby follows a walking player up a hill.
- 40 babies cost hardly more per tick than 40 adults. Measure it, because the lowering is extra work.

## Not in the first version

- Faster bites and breathing for small ones. The damage is tied to ticks of the animation.
- Skins of their own for babies.
- Feeding and warmth. They come with hatching.
