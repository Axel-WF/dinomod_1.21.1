# Growing dinosaurs

**Status:** size, strength and the shapes of the Tyrannosaurus, the Spinosaurus and the Triceratops work, with `/dinomod growth set`. The owner approved the first two. The babies of the other three are just small. Nothing grows by itself yet, and babies still behave like adults.

Babies like in ARK: a big head on a small body, slowly growing into the full animal. How to get one is in [TAMING.md](TAMING.md). That builds on this, so this comes first.

## What the player sees

- A newborn is small, with a big head, big eyes, short legs and a short tail.
- It grows a little all the time, without jumps, until it looks exactly like an adult today.
- It keeps its colors for life.
- It needs protection. It never teleports to its owner, like every other tame.
- A neglected baby loses health and can die for good, slowly and with clear signs. Its [wounds](../README.md#wounds) already show lost health, because it wears the skin of an adult. Cold and hunger come with hatching, see [TAMING.md](TAMING.md#babies).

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
| Tyrannosaurus | 2 hours | 5.2 blocks | 13.6 | 22.6 |
| Spinosaurus | 2 hours | 6.4 | 16.4 | 27.0 |
| Triceratops | 2 hours | 3.8 | 10.2 | 17.8 |
| Utahraptor | 45 minutes | 1.9 | 5.1 | 8.5 |
| Pteranodon, standing | 45 minutes | 1.7 | 4.2 | 6.4 |
| Megalodon | 2 hours | about 6 | about 16 | 25.0 |

- **Size:** 25% of the adult at birth, then in a straight line to 100%.
- **Health, damage and most torpor:** 10% at birth, then in a straight line. A newborn Tyrannosaurus has 20 health.
- **Server setting:** the game rule `dinomodGrowthSpeed`, in percent. 100 is normal, 0 stops growing.
- It only grows while its chunk is loaded, like vanilla animals.

### Shape of a newborn

Sizes compared to the trunk, which stays at 1. A bone that is not listed is as big as the one it hangs on.

| Part | Bone | Newborn |
|---|---|---|
| Head | `head` | 1.4, Triceratops 1.25 |
| Eyes | `eye`, `eyelid` | 1.25 times the head. The Tyrannosaurus has painted eyes, which only grow with the head |
| Neck | `neck_lower` | 0.85 |
| Hind legs | `thigh` | 0.8 |
| Arms | `arm` | 0.8, Triceratops 0.782 |
| Tail | `tail_1` | 0.75 |
| Crest | `crest` | Spinosaurus 0.7, Utahraptor 0.6, Pteranodon 0.4 |
| Sail | `sail_chest`, `sail_torso`, `sail_body`, `sail_tail`, `fin_1`, `fin_2` | Sunk into the back by 26, 28, 26, 20, 14 and 4 pixels, so about half of it shows |
| Horns and frill | `horn`, `nose_horn`, `frill` | 0.35, 0.5 and 0.75. At 0.5 the long horns look like needles |

- **Sail:** it has several pieces along the back. Smaller ones would leave gaps between them, so they are lowered into the body instead. Check that nothing comes out at the belly.
- **Head:** it was 1.6 in the first plan. With that, the Triceratops has his face in the ground while he just stands there, and the others in most bites.
- **Front legs of four-legged animals** follow from the hind legs, or the body tips over: `1 - (1 - hind) * hip height / shoulder height`. For the Triceratops that is `1 - 0.2 * 72 / 66`.
- **Megalodon:** shark pups look like small adults. Only `head` 1.15, and look closely at the seam behind it.

## How it works

### New classes

| Class | Job |
|---|---|
| `entity/Growth` | How far one dinosaur has grown, and its size and strength. Same pattern as `Torpor` and `Stamina`. Still to come: `tick` and `stage()` |
| `animation/NewbornShape` | The table above for one species. Comes from the last argument of `DinosaurSpecies.load` |
| `animation/Proportions` | Turns the grown share into a size per bone, and keeps feet and head where they belong |

### Time

- `Growth` holds the grown share from 0 to 1 and saves it as `Grown`. **Without that tag it is an adult**, so dinosaurs in existing worlds stay as they are.
- It stores the share, not the remaining time. Changing the game rule never makes anyone younger.
- **Do not use vanilla's age for growing.** Its clients only know baby or not, and it would be a second truth. Override `isBaby()` (share below 1), `setBaby(baby)` (sets it to 0 or 1), and `getAgeScale()` (always 1, or vanilla halves the box and the shadow again). Vanilla's age stays free for the breeding pause.
- `AgeableMob.finalizeSpawn` turns some animals of a natural group into babies with `setAge`. Pass a group with `new AgeableMobGroupData(false)`, so that only nests and herds decide this.
- `getBreedOffspring` returns a new dinosaur of the same type, once in `DinosaurEntity` instead of in all six species. Then a spawn egg used on an adult gives a baby, like for cows.
- `load` has to run before those of torpor and stamina, because both clamp to the maximum.
- The game rule needs two small `@Invoker` mixins (`GameRules.register` and `IntegerValue.create`). Both are not public, and Architectury has nothing for it.

### Size and strength

- `Growth` puts transient modifiers on the attributes. They are not saved, but set again from the share. Later stats change the base values, so both work together.

| Value | Factor |
|---|---|
| `SCALE` | 0.25 to 1. Model, hitboxes, reach, camera, seat and shadow follow already |
| `MAX_HEALTH`, `ATTACK_DAMAGE`, `ATTACK_KNOCKBACK`, `KNOCKBACK_RESISTANCE` | 0.1 to 1 |
| `MOVEMENT_SPEED` | Fourth root of scale times leg size |
| `STEP_HEIGHT` | Scale, but never under 1 block, or it could not follow anyone uphill |
| `SAFE_FALL_DISTANCE` | Leave it. Small animals fall well |
| `Torpor.max()`, `Stamina.max()` | 0.1 to 1, and 0.5 to 1 |
| Speed in `Flight` and `Dive` | Square root of the scale. These are fixed numbers, not attributes |

- **Why the fourth root:** animals of the same shape run as fast as the square root of their leg length, and the ground speed here is the attribute squared. A newborn Tyrannosaurus runs 4.5 blocks per second with quick little steps, the adult 10.
- **Following:** a player walks 4.3 blocks per second, and a newborn Triceratops only runs 3.4. Babies follow at 4.6 or more, with `speedModifierFor`.
- **Health:** keep the share, not the points, whenever the maximum changes. Not while loading.
- **Steps:** change everything in steps of 0.1%. That is 7 seconds and a quarter of a pixel for the big ones, so nobody sees it. Send the share with the same steps.
- **Walls:** vanilla only pushes growing animals out of walls up to 4 blocks high. Before each step, check whether the bigger box is free. If not, look for a free place right next to it (`Level.findFreePosition`). **If there is none, it stops growing until it has room**, and the inventory screen says so. With a rider never move it, just wait.

### Shape

- `Pose` gets a size per bone, which `clear` sets to 1. `Skeleton.apply` and `DinosaurModel.setupAnim` use it. Vanilla resets the size of model parts by itself, and the saddle copies it from the bone.
- The sizes in the table are **absolute**. `Proportions` divides each by the size of the bone it hangs on. So nobody has to calculate how to stop a small neck from shrinking the head.
- Several effects can change the same bone, like growing and later the bigger crest of a male. Multiply their absolute sizes before dividing.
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

| What | Where | From |
|---|---|---|
| Fighting at all | `DinosaurEntity.canAttack`, which every target goal asks | Juvenile |
| Running from whoever hurts it, also when tame | `hurt` calls `fleeFrom`, which only drops the fight for tame ones today | Only babies |
| Attacking on sight and hunting | `AttackOnSightGoal`, `FishGoal`, `SmellPreyGoal` | Adolescent |
| Roar, pounce, charge, take-off | `DinosaurEntity.perform`, `Pouncing.start`, `Charging`, `Flying` | Adolescent |
| Saddle and riding | `Riding.accepts`, which the saddle slot and the right-click both use | Adolescent |
| Breaking trees | `TreeBreaker.isActive` | Adult |

- The Megalodon and the Spinosaurus swim from birth.
- Sounds: all go through `play`, `playLocally`, `slap` and the breath in `tick`. Give them one factor each for pitch (up to 1.6) and volume (down to 0.4).
- Loot: vanilla gives none for babies because of `isBaby`. That would also be true at 99%, so let `shouldDropLoot` and `shouldDropExperience` start at adolescent.

## Order

1. ✓ **Size and strength:** `Growth`, attributes, saving, sending, and `/dinomod growth set <targets> <percent>`. Now it can be tried without breeding.
2. ✓ **Shape** on the Tyrannosaurus, with feet, head and steps. **Show it to the owner at 0, 10, 50 and 100% before going on.**
3. **The other five.** ✓ Spinosaurus, ✓ Triceratops. Still missing: Utahraptor, Pteranodon, Megalodon, and the speeds in `Flight` and `Dive`.
4. **Behavior** per stage, sounds, following.
5. **Time:** growing by itself, the game rule, walls.
6. README, `CODE_GUIDE.md` (a new species needs a newborn shape) and the checklist there.

In the tools folder, `HitTest_growth.java`, `ClientShow_growth.java` and `ClientShow_growth_swim.java` check steps 1 to 3. Give them the next species. `HitTest_adults.java` prints all hitboxes of adults, to compare them with the version before.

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
