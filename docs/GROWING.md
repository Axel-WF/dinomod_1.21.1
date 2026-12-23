# Growing dinosaurs

**Status:** planned, nothing is built yet.

Babies like in ARK: a big head on a small body, slowly growing into the full animal. This plan covers growing. Breeding, eggs and mutations build on it and are sketched at the end.

## What the player sees

- A newborn is small, with a big head, big eyes, short legs and a short tail.
- It grows a little all the time, without jumps, until it looks exactly like an adult today.
- It keeps its colors for life.
- It needs protection. It never teleports to its owner, like every other tame.
- A neglected baby loses health and can die. Its [wounds](../README.md#wounds) already show that, because it wears the skin of an adult. Whether hunger should look different from a fight is open.

| Stage | Grown | What changes |
|---|---|---|
| Baby | 0 to 10% | Follows its owner, runs from danger, cannot fight |
| Juvenile | 10 to 50% | Bites weakly |
| Adolescent | 50 to 100% | Fights for its owner |
| Adult | 100% | Saddle, riding, breaking trees, breeding |

The stages only decide what it can do. Size and shape change smoothly.

## Decisions for the owner

| Question | Suggestion |
|---|---|
| How long does it take? | 2 hours for the big ones, 45 minutes for the Utahraptor. **Asked before, not answered yet.** |
| How can servers change it? | A game rule for the speed. The mod has no config file so far, and a game rule needs none. |
| How small is a newborn? | 25% of the adult: Tyrannosaurus 5.7 blocks, Spinosaurus 6.7, Utahraptor 2. Below that the skin's pixels get very fine. |
| Does it grow while nobody is near? | No, only while its chunk is loaded, like vanilla animals. |
| Does it have to be fed? | Not in the first version. Feeding could make it grow faster later. |
| Are there wild babies? | Not at first. Later with parents that defend them. |

## How it works

### Size

- Everything already follows the vanilla `scale` attribute: model, hitboxes, reach, camera, seat. Growing puts a modifier on it that ends at 0 for an adult. The Utahraptor's own 0.7 stays the base.
- Vanilla halves the movement box of babies a second time (`LivingEntity.getAgeScale`). Return 1 there.
- Speeds, step height, health, damage, torpor and stamina do not follow the scale. They need the growth too. Keep the share of health when the maximum changes.
- Change the size in small steps, not every tick, and check that a dinosaur next to a wall or under a roof does not get stuck in it.

### Shape

- Each species lists a few bones with their size as a newborn, for example `head` 1.6. The factor moves to 1 as it grows. First values to tune by eye:

| Part | Newborn |
|---|---|
| Head | 1.6 |
| Eyes | 1.25 on top of the head |
| Neck | 0.85 |
| Legs and arms | 0.8 |
| Tail | 0.75 |
| Special part (sail, crest, horns, frill) | 0.4 |

- A bone passes its size on to all bones below it. So set it once at the start of a chain (`tail_1`, `thigh`), and divide it out where it should stop, like the head after the neck.
- The sail of the Spinosaurus hangs on several bones, so all of them need the factor. The Tyrannosaurus has painted eyes without their own bone, so his eyes only grow with the head.
- `Pose` and `Skeleton` only know rotation and position today. Both need a size per bone, and `Skeleton.apply` has to use it, because hitboxes, seat and foot placement read the bones from there.
- `DinosaurModel` has to set the size of every bone in every frame, also for adults. All dinosaurs of a species share one model.
- Hitboxes: their places follow the bones, but `HitboxRig` measures their sizes once per species. Multiply them by the bone's size, or a baby's big head has a small box.

### Animations

- No new ones are needed to start with. All existing ones play on the smaller body.
- **Shorter legs leave the feet in the air.** While it stands, lower the whole body by what the legs lost. Not while it lies down or swims, because there the belly or the water carries it. Blend between the two in `fall` and `wake`.
- Multiply `walkStride` and `runStride` by the leg size, or the feet slide.
- The big head can reach the ground in `bite_low`, `eat` and `sleep`. Check those first.
- Play them a bit faster, and the sounds higher.

### Time

- Use vanilla's age. It is saved, `isBaby` works with it, and breeding expects it. It counts from a negative number up to 0.
- Clients only learn whether something is a baby, not how old it is. Send how much it has grown, in percent, like stamina.
- Store the grown share instead of the remaining time, so a changed game rule does not make anyone younger.

### What babies must not do

- Carry a saddle or a rider, break trees, attack on sight or pounce.
- Run, fly or dive as fast as an adult.

## Order

1. A command `/dinomod growth set <targets> <percent>` and the size. Now growing can be tried without breeding.
2. The shape, first on the Tyrannosaurus. **Show it to the owner at 0, 10, 50 and 100% before going on.**
3. Hitboxes, feet and all animations at those sizes.
4. Health, damage, speed and what each stage may do.
5. Time, saving and the game rule.
6. Values for the other species. Every new dinosaur gets its own from then on.

## Checks

- An adult looks and behaves exactly as before, down to the hitboxes.
- Feet touch the ground at 0, 10, 50 and 100% while standing, walking and running, and the body does while lying down.
- Growing next to walls, under a roof, in water, in the air, while asleep and while being ridden at 100%.
- Saving and loading keep age, size and colors, on Fabric and NeoForge.
- Another player sees the same size.
- 40 babies cost no more per tick than 40 adults.

## After that: breeding

- Two tame adults of the same species, fed with their favorite food, make an egg. Whether they need to be male and female is open.
- The egg keeps the colors of both parents. Its look, how it hatches and whether it needs warmth are open. The Megalodon would give birth instead, like many sharks.
- **Colors:** each region comes from one of the two parents at random.
- **Mutations:** a small chance that one region gets a color its species never has there in the wild. The Amber Deinocroton (see [ANIMALS.md](ANIMALS.md#items)) raises it to about 10%. Only one region per baby, so a completely black Tyrannosaurus takes generations.
- Violet and pink appear in no species in the wild so far. Keep it that way in new palettes, so at least those two always mean a mutation.
