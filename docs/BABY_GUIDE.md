# Giving a dinosaur the shape of a baby

Every species needs this. It is one entry in its entity class and takes no modeling, painting or animating: the game takes the adult model and changes the size of some bones. Do it when the model and the animations are final. How growing works inside is in [GROWING.md](GROWING.md).

All tools here are in `C:\Users\Axt_e\Documents\Blockbench-models\tools`. They work in a copy of the repo, on a hidden screen, so the owner can keep playing.

## Steps

1. Pick the numbers with the table below. On four legs, let `baby_test.py legs` calculate the arms.
2. Write them as the last argument of `DinosaurSpecies.load`.
3. Run `baby_test.py <species>`. Read the numbers, look at **every** picture, change the numbers, repeat.
4. Run it once with `neoforge pictures`, and see that the adults [did not change](#checking).
5. Show the owner `1_shape.png` and `2_sizes.png`. Commit when he likes it.

```java
new NewbornShape.Parts(
    Map.of("head", 1.4F, "eye", 1.75F, "eyelid", 1.75F, "crest", 0.7F, "neck_lower", 0.85F, "thigh", 0.8F, "arm", 0.8F, "tail_1", 0.75F),
    Map.of("sail_chest", 26.0F, "sail_torso", 28.0F))
```

The first map holds sizes, the second one how many pixels a part is sunk into the body. Leave the second one out if nothing is. A third value, `chinHeight`, is only for species that [carry their head low](#a-low-head). `Map.of` takes 10 entries, after that use `Map.ofEntries`. `NewbornShape.Parts.SAME` means a baby that is only small.

## The numbers

They describe a **newborn**. Everything in between is blended by itself, and at 100% it is exactly the model.

| Part | Bone | Start with | Why |
|---|---|---|---|
| Head | `head` | 1.4 | The most important one. Less when there is no neck (Ichthyosaurus 1.55). When it hangs low, give it a `chinHeight` instead, see [below](#a-low-head) |
| Eyes | `eye` **and** `eyelid` | 1.25 times the head, so 1.75 | Forget the eyelid, and the eye does not close |
| Neck | `neck_lower` | 0.85 | `neck_upper` follows |
| Hind legs | `thigh` | 0.8 | |
| Arms, on two legs | `arm` | 0.8 | |
| Arms, on four legs | `arm` | calculate it | See below |
| Tail | `tail_1` | 0.75 | The whole tail follows |
| Crest, feathers | `crest`, `wing` | 0.5 to 0.7 | Babies have hardly any of what adults show off with |
| Horns | `horn` | 0.35 | At 0.5 long horns look like needles |
| Frill | `frill` | 0.75 | |
| Fins | `dorsal_fin`, `pectoral` | 0.8 to 0.85 | |
| Spikes, plates | each one, `armor_...` | 0.5 | They sit on the skin with their joint, so they shrink towards it without gaps |
| Weapon at the end of the tail | `tail_club` | 0.55 | Smaller than the tail, but not thinner than its tip |
| Sail | `sail_...` | sink it | See below |

- **The owner likes them funny.** He kept the long snout of the baby Spinosaurus on purpose. When in doubt, go for the bigger head.
- Do not list the trunk (`body`, `torso`, `chest`). It is 1, and everything else is compared to it.

### How the sizes work

- **A bone passes its size on to everything that hangs on it**, until another listed bone takes over. `tail_1` is enough for the whole tail.
- **A size is always compared to the trunk, not to the bone it hangs on.** A crest with 0.7 on a head with 1.4 has 0.7 of its adult size, not 0.98.
- Leave out `left_` and `right_`. One entry covers both sides.
- A name that does not exist stops the game while loading, and the message says which one.
- Bones that hang on the same one do not know of each other. If a crest is made of `crest_base` and `crest_1`, both on the head, list both.
- The model needs `body` and `head`, and with legs `toe_middle`. Without `neck_lower` and `neck_upper` nothing lifts the head out of the ground, so keep what hangs from it small. A spider stands on the tips of `leg_1_foot` to `leg_4_foot`.

### Shrink or sink?

- **Shrink** a part that is one chain of bones: horns, a crest, a tail, a frill.
- **Sink** a part that is made of several pieces side by side along the body, like the sail of the Spinosaurus. Each piece shrinks around its own joint, so smaller ones would leave gaps. Sunk by about half of what sticks out, it looks half as high and has no gaps.
- **A part can only change if it is a bone of its own.** A shorter snout needs one, like `upper_jaw` and `jaw_front` of the Deinosuchus. A new bone without a rotation leaves the adult as it was, but compare the [hitboxes](#checking).
- **What only a baby has lies inside the adult.** A box a little smaller than the head, on a bone of its own that is bigger in a newborn than the head around it, comes out of the skin there and sinks back in as he grows. The Tyrannosaurus has his round pupils that way, and smooth skin over his scars. Every such box costs drawing time in the adult as well, so keep them few. With a long snout inside a round face, both would show at once while he grows. Then give his `NewbornShape.Parts` a `Face(0.3F, 0.42F)`: up to 30% he has the face of a baby, and by 42% it has turned into the one of an adult. `half_face.py <picture> <species>` shows it for every age without starting the game.
- **A number below 0 raises a part.** The newborn Pulmonoscorpius holds up its claws, which are too big for its short legs.
- What is sunk has to stay hidden: the trunk must be thicker than the part, and it must not come out at the belly. Look at it from the side and from below.
- Pieces on a tail with 0.75 already sit lower. Sink them less, so the upper edge has no steps.

### A low head

A big head on short legs ends up on the ground when the adult already carries it low. The game only lifts it out of the ground, so the newborn Ankylosaurus stood there with his snout in the grass. A smaller head would fix that and take away what makes a baby cute.

The third value of `Parts` keeps the chin up: `new NewbornShape.Parts(sizes, Map.of(), 0.8F)` bends the neck until the chin is at least 0.8 times as high as the adult's **in the same pose**. So he holds his big head up and looks at you, and still reaches the grass when he grazes, because there the adult's chin is at the ground as well. 0 is off, and that is what everybody else has.

**You need it when** `head lowest` in `idle` is around 0 for the newborn, but far above 0 for the adult.

**Not for a long, heavy head,** like that of the Deinosuchus. `chinHeight` turns the neck up until the back of the jaw is high enough, and then the snout points at the sky. Raise the head with a number below 0 in the second map instead.

### Four legs

Hips and shoulders are at different heights. With the same size for all legs, one end would hang lower than the other. This keeps the back level:

```
arm = 1 - (1 - thigh) * hip height / shoulder height
```

`python baby_test.py legs <species>` calculates it. It also takes the path of a `.geo.json` that is not in the repo yet.

- If the shoulders are lower than the hips, the arms get smaller than the legs (Triceratops 0.782). If they are higher, they stay bigger (Pteranodon 0.844).
- **Big paws** are cute: list `foot` and `hand` with 1.1. They make the arm longer than the formula thinks, so take a bit off it, until `baby_pose.py` shows `hand` and `foot` equally high in `idle`.
- **An animal that walks on four legs and runs on two** needs the same number. The body is always lowered by the lowest foot, and hands in the air do not count.

## What happens by itself

Do not work around any of this in an animation or a species class:

- The body moves down until the shorter legs stand on the ground, and not while it lies, swims or flies.
- The neck bends up when the bigger head would end up in the ground.
- Steps are shorter and quicker, so the feet do not slide.
- Hitboxes, saddle, rider, wounds and camera follow.
- Health, damage, speed, torpor and stamina. Walking, flying and diving speeds need nothing either.

## Checking

```
python baby_test.py legs <species or .geo.json> [thigh]
python baby_test.py <species> [fabric|neoforge] [numbers|pictures]
python run_test.py HitTest_boxes_full.java
python baby_pose.py <species> '{"head": 1.4, ...}' ['{"claw_arm": -7}'] [head claw ...]
```

The last one calculates how low parts of a newborn get in each animation, next to the adult, without starting the game. Use it to find the numbers.

The others use the repo as it is on the disk, also what is not committed. For work outside the repo, set `DINO_REPO` to your copy. The species has to be in the game already, with its constant in `ModEntityTypes` in capitals and its saddle called `<species>_saddle`. The numbers only work on fabric: on neoforge the server cannot send the herd list to the test player. Only one run at a time, for all agents together, because they share a port, a hidden screen and the folder with the pictures.

**The adults must not change.** `HitTest_boxes_full.java` prints every box of an adult of each species. Run it twice, with `DINO_REPO` on a copy of the last commit and on yours, and compare the lines. Add a new species to its `NAMES`. Do not rely on `baby_test.py adults`: from the seventh species on, its animals stand in land that is not loaded.

### Numbers

Heights are in blocks above the ground, negative means inside of it.

| Line | Good |
|---|---|
| `standing on` | Every foot within 0.01 of 0. **Front feet off, hind feet right? Then `arm` is wrong** |
| `lowest foot` in idle and attacks | -0.02 to 0.02. More while it moves, falls or lies is normal |
| `head lowest` | Not under -0.02 in attacks. Up to about -0.15 asleep and -0.35 for a moment while it falls. **Compare with 100%**: what the adult does as well is the animation, not the shape |
| `follows with up to` | Lower for smaller ones, by the square root of the size |
| `floating at` | Both numbers nearly the same. Ignore it for what lives in the sea |
| `saved and loaded` | Pairs are equal |
| `problems` | `none`, or nothing |

### Pictures

They are in `tools\baby_<species>`.

| Picture | Look for |
|---|---|
| `1_shape` | Would you want to have it? Does the newborn look different from the adult even without a size to compare? Steps and gaps at neck, tail and crest |
| `2_sizes` | All four next to each other |
| `3_boxes_and_back` | Boxes fit tightly around head, legs and tail. Level back |
| `4_attack_and_roar` | Head not in the ground, neck not broken |
| `5_asleep` | Belly on the ground, head attached |
| `6_moving` | Running, or flying |
| `7_floating` | Same water line on all four |
| `8_riding_at_50` | Saddle on the back, rider on the saddle |

## What went wrong

- **Heads of 1.6.** They were in the ground in most bites, and those of the Triceratops even while he just stood there.
- **Smaller sail pieces.** Gaps. That is why sinking exists.
- **The same size for four legs.** The back tips over.
- **Shrinking a crest at its foot.** The foot of the Parasaurolophus' crest covers his forehead, so a smaller one left a gap above the bill. It keeps the size of the head, and the tube behind it gets smaller piece by piece.
- **Lists longer than 10.** The Ankylosaurus has 19 kinds of spikes. His sizes are put together in a method of their own, `newborn()` in `AnkylosaurusEntity`, with a loop over the names.
- **A closed eye in a picture.** They blink. Look at a second picture before you search for a missing eye.
- **A size per axis,** like only narrower. It skews everything that hangs on the bone as soon as it turns sideways: necks by 7°, arms by 15°. Do not add that.
- **Lids over eyes that got much bigger.** They only move down as far as in the adult, so they do not close any more, and raised lids stick out above the eye like a helmet. Keep the lids smaller than the eye, and look at him with his eyes shut.
- **A step behind the head of the Megalodon.** He has no neck, so the end of his trunk (`neck_upper`) has to grow a bit with the head.
- **Believing a strange result.** Babies that floated too low were stuck under the glass lid of my own test tank. A shark that did not move had an owner who did not notice the water. Look at the picture before you change the code.
- **Starting something else in the same Python session while a long test ran.** It killed the test. Run it in the background and wait.

## All species so far

| | Head | Eyes | Neck | Legs | Arms | Tail | Special |
|---|---|---|---|---|---|---|---|
| Tyrannosaurus | 1.4 | 2.15, lids 1.74 and raised by 1 | 0.85 | 0.8, `foot` 1 | 0.8 | 0.8 | Snout 1.25 (`muzzle`), `chin` 1.13, lower jaw raised by 4.3, so that less of it shows. Brows 0.6, teeth 0.95, spikes 0.5. Round pupils and skin without scars come out of his head, [see](#shrink-or-sink) |
| Spinosaurus | 1.4 | 1.75 | 0.85 | 0.8 | 0.8 | 0.75 | Crest 0.7, sail sunk by 26, 28, 26, 20, 14 and 4 |
| Utahraptor | 1.45 | 1.85 | 0.85 | 0.8 | 0.8 | 0.75 | Snout 1.2 to 1.28 and jaw 1.27, so shorter than the head, brow 0.62, crest 0.7, mane 0.6, wing feathers 0.5 |
| Triceratops | 1.25 | 1.6 | 0.85 | 0.8 | 0.782 | 0.75 | Horns 0.35, nose horn 0.5, frill 0.75 |
| Pteranodon | 1.5 | 2.05 | 0.85 | 0.8 | 0.844 | 0.75 | Crest 0.42, both halves of the beak and the tongue 0.88 |
| Parasaurolophus | 1.4 | 1.75 | 0.85 | 0.8 | 0.762 | 0.75 | Crest tube 1.2, 1.0 and 0.55 for `crest_1`, `crest_2` and `crest_3` |
| Pachycephalosaurus | 1.35 | 1.7 | 0.85 | 0.82 | 0.8 | 0.78 | Spikes 0.55, no dome yet. His jump for joy (`leap`) was made for exactly these |
| Ankylosaurus | 1.45 | 1.85 | 0.85 | 0.8 | 0.787 | 0.75 | `chinHeight` 0.8. Horns 0.6, cheeks 0.75, spikes 0.5, on the tail 0.45, club 0.55 |
| Stegosaurus | 1.45 | 1.8 | 0.85 | 0.8 | 0.698 | 0.75 | `chinHeight` 0.8. Plates and spikes 0.45 |
| Allosaurus | 1.4 | 1.75 | 0.85 | 0.8 | 0.8 | 0.75 | Horns 0.6 |
| Argentavis | 1.4 | 1.6 | 0.85 | 0.85 | 0.7 (wings) | 0.6 | |
| Chimerarachne | 1.4 | 1.9 | | `leg_1` to `leg_4` 0.85 | | 0.6 | No neck. Fangs 0.75, feelers 0.8, abdomen 1.1 |
| Pulmonoscorpius | 1.75 | 2.4 | | `leg_1` to `leg_4` 0.7 | 1, `claw` 1.3 | 0.5 | No neck. Head raised by 4 and claws by 7. Stinger 0.6, spikes on the claws 0.5 and 0.4 |
| Compsognathus | 1.6 | 2.1 | 0.8 | 0.75 | 0.8 | 0.6 | |
| Dodo | 1.5 | 1.62 | 0.8 | 0.8 | 0.75 (wings) | 0.5 | `newbornSize` 0.45, or nobody would see it in the grass. Beak and jaw 1.15. Its yellow down is an `Overlay` until it is half grown |
| Aurochs | 1.22 | 1.75 | 0.86 | 1.06 | 1.077 | 0.78 | `newbornSize` 0.55 of a cow. Ears 1.5, horns 0.22 |
| The [small animals](../README.md#small-animals) and [critters](../README.md#critters) | 1.2 to 1.45 | 1.4 to 1.8 | 0.9 | 0.85 to 0.9 | 0.85 to 0.92 | 0.6 to 0.85 | `newbornSize` 0.45, the Leptolepis 0.5. All numbers are in `SimpleAnimals` |
| Smilodon | 1.6 | 2.1 | 0.85 | 0.72, `foot` 1.1 | 0.675, `hand` 1.1 | 0.65 | Sabers 0.8 |
| Mammoth | 1.55 | 2.9 | 0.85 | 0.74 | 0.763 | 0.65 | Ears 2.1, trunk 0.85, tusks 0.3, `hair_belly` 0.75. The long trunk makes it hold its head up |
| Megaloceros | 1.5 | 2.7 | 0.84 | 1 | 1 | 0.8 | Ears 2.4. Long legs on purpose |
| Doedicurus | 1.42 | 1.85 | 0.9 | 0.82 | 0.82 | 0.72 | `newbornSize` 0.43, `chinHeight` 0.8. Ears 1.6, club 0.6, spikes 0.35, claws 0.8 |
| Deinosuchus | 1.6 | 3.7 | 1 | 0.8 | 0.79 | 0.55 | `newbornSize` 0.1, so it is 2 blocks long. Snout 1.1, its halves 1.05 (`upper_jaw`) and 1.03 (`jaw_front`), lower jaw 1.48, brows 2.2 with ridges 1.6 or it looks angry, fangs 0.4 to 0.45, plates 0.5. Head raised by 10 |
| Brachiosaurus | 2.3 | 3.0 | 0.62 | 0.66, `foot` 0.8 | 0.706, `hand` 0.8 | 0.62 | `newbornSize` 0.14 instead of 0.25, so it is 2 blocks high |
| Quetzalcoatlus | 1.45 | 2.0 | 0.85 | 0.8 | 0.854 (wings) | 0.85 | Beak 0.75 (`snout` and `jaw_front`), crest 0.7. `newbornSize` 0.16 |
| Megalodon | 1.68 | 3.9 | 1.3 to 1.42 | | | 1.08 to 0.54 | `newbornSize` 0.16. Snout and jaws 1.6, teeth 0.78, back fin 0.72, side fins 1.3. Trunk and tail are pulled together (`pulled`), so he is short and round |
| Mosasaurus | 1.8 | `baby_eye` 5.5, `eye` 0.5 | 1.3 to 1.42 | | | 0.98 to 0.55 | `newbornSize` 0.15. The real `snout` 0.72 and `jaw` 0.9 are small enough to hide in the others. `baby_muzzle` 2.05, `baby_chin` 1.95, `baby_slope` and `baby_brow` 3.0 are hidden inside the head of an adult and make a round forehead and a short, blunt muzzle. Everything is pulled together (`pulled`), so he is short. His face changes between 30% and 42% (`Face`) |
| Elasmosaurus | 2.15 | `baby_eye` 3.3, `eye` 0.6 | 0.98 to 0.93 | | | 0.7 | `newbornSize` 0.16. The neck is short because each of its bones is pulled into the one before it (`pulled` in `NewbornShape.Parts`), and stays thick. `baby_brow`, `baby_bridge` and `baby_eye` are hidden inside the head of an adult |
| Dunkleosteus | 1.62 | 3.0, `eye_ring` 2.9 | 1.22, `neck_upper` 1.32 | | | 0.9 to 0.44 | `newbornSize` 0.24. `torso` 1.07 and `chest` 1.18 are listed on purpose and make the trunk round. The armor over the eyes and the jaw are raised (`sunken` below 0) |
| Ichthyosaurus | 1.55 | 1.7 | 1, `neck_lower` 1.08 | | | 0.88 to 0.56 | `newbornSize` 0.28. `baby_brow` and `baby_cheek` 1.75: bones that are hidden inside the head of an adult and make a round forehead and cheeks |
| Archelon | 1.9 | 2.75 | 0.95 | `pelvic` 1.05 | `pectoral` 1.2 | 0.7 | `newbornSize` 0.15. Smooth and round: `baby_shell` 2.0 and `baby_cheek` 2.95 are hidden inside the adult, and the ribs and the ridge of the shell are sunk into it until it grows |

The Ankylosaurus follows what fossils show: young ones of his relative Pinacosaurus had a nearly smooth back and no club yet. So you can see how old he is by his spikes, and he grows into his weapon.
