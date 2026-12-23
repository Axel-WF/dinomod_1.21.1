# Making a dinosaur model

How to make a dinosaur that is as good as the **Utahraptor** and the **Spinosaurus**. Those two are the quality bar: every new one stands next to them before it counts as finished. The next one is the Triceratops, see [the last section](#next-triceratops).

The technical rules (file formats, required bones, color regions, animation names) are in the [README](../README.md). Sizes are in [ANIMALS.md](ANIMALS.md).

## Before you start

- **The owner sends a reference picture with every request.** Wait for it, and do not start from a picture you found yourself. Look at it again before each round.
- **Read the size in [ANIMALS.md](ANIMALS.md).** 16 pixels are one block. Changing the size later means building the model again.
- **Work in this order, and stop after each step marked with ✋ until the owner has seen it:**
  1. Shape, unpainted, in Blockbench ✋
  2. Paint and color regions ✋
  3. Animations ✋
  4. Saddle, unpainted ✋ then painted
  5. Code, then he tries it in the game ✋
  6. Commit and push, only when he says so
- **The shape has to be right before anything else.** The Spinosaurus was painted first and reshaped after, so the skin had to be made twice.
- He likes to watch in Blockbench, so update the open project after every round. Never use his mouse, keyboard or window focus, never open dialogs, and leave his other tabs alone.
- Name weak spots yourself when you show something. He sees them anyway.

## Tools

They live in `C:\Users\Axt_e\Documents\Blockbench-models\tools`, outside the repo.

| File | What it does |
|---|---|
| `build_spinosaurus.py`, `build_utahraptor.py` | Build the model from a table of bones and cubes, pack the UV, run the checks, draw previews. Copy one as the start for a new species. |
| `paint_spinosaurus.py`, `paint_utahraptor.py` | Paint the texture and the region map, with checks and previews. |
| `animate_spinosaurus.py`, `animate_utahraptor.py`, `raptor_rig.py` | Animations with leg IK, contact sheets and checks. |
| `ptera/` | The same for the Pteranodon, the only one so far that walks on four legs. |
| `build_*_saddle.py`, `paint_spinosaurus_saddle.py` | Saddles. |
| `preview_tex.py` | Draws a model from any side, in any pose, tinted like in the game. |
| `dino_tools.py` | Blockbench files, a sheet with the finished look, frames of an animation, a flicker check. Run it without arguments for help. |
| `spinosaurus_contract.md` | Length and key moments of every animation. |
| `server_test.py`, `ptera/client_show.py` | Test servers, and a client on a hidden desktop for screenshots. |
| `examples/` | References and finished pictures to compare with. |

The build, paint and animate scripts write straight into the repo. In a copy, change the species name in every path first.

## Shape

### What makes the good ones good

- **A silhouette you recognize at once.** Look at it in one flat color from the side. The Utahraptor has an upright S-shaped neck, a deep chest and a tucked belly. The Spinosaurus has his sail, long snout and heavy front.
- **Nothing is a tube.** This was the biggest mistake on the first Spinosaurus: neck, trunk and tail were equally thick, and the arms were straight planks. Every part changes its thickness along its length:
  - Trunk: deepest behind the arms, belly line rising to the hips, waist narrower than shoulders and hips.
  - Tail: every step smaller than the one before, in width and height, down to a slender tip.
  - Limbs: thick muscle near the body, narrow joint, thick muscle again, slim wrist or ankle. The front view tapers too.
- **Stepped boxes make round shapes.** A core box plus thinner boxes on back, belly and sides reads as a barrel. One big box reads as a box.
- **Limbs grow out of the body.** Shoulder and hip pieces overlap the trunk. The elbow is bent and sits behind the shoulder.
- **Measure limbs in the reference,** joint to joint, and convert them to pixels. Guessing made the Spinosaurus' arms far too short.
- **Hands and feet are finished parts:** separate fingers and toes, slightly curled, with claws in two pieces that hook down.
- **The head decides.** Different heights for snout, brow and skull, a strong jaw muscle, a lower jaw with its own shape. From the front it must not be flat.

### Rules

- Whole numbers for cube sizes, box UV, rotate bones and never single cubes. `right_` bones are mirrored to `left_`.
- **Teeth are flat planes** cut out by transparency. No 3D tooth cubes, also not in front. Feathers, sails and fins are flat or thin and cut out the same way.
- Eyelids are separate cubes that hide inside the head and slide over the eye. Without them he cannot sleep.
- **A long mouth needs a cheek membrane:** a flat red plane per side in the bone `jaw`, inside the skull while the mouth is shut, stretched across the corner when it opens. Without it you look straight through the head.
- The seat: a flat place on the back, at least as wide as a player, in front of or away from sails and feathers. Test it with a player-sized dummy and remove the dummy before showing the model.
- No flickering: nearly parallel faces at least 0.12 pixels apart, also with every joint turned by 10 degrees.
- No gaps at neck, hips and tail when they bend.

### How big the finished ones are

| | Length in pixels | Bones | Cubes | UV size | Texture |
|---|---|---|---|---|---|
| Utahraptor | 194 with tail feathers (shown at scale 0.7) | 75 | 107 | 256 x 256 | 512 x 512 |
| Spinosaurus | 433 | 81 | 179 | 512 x 1024 | 1024 x 2048 |

More cubes are fine where they carry shape: body, limbs, head. Save them on large flat parts.

### Check before showing

Side, front, top, three quarters from front and back, close-ups of head, arms and legs, next to the Utahraptor and the Spinosaurus at the same height. Then ask: do these come from the same careful artist?

## Paint

### Style

- Hard Minecraft pixels: no gradients, no blur, no noise. One skin pixel is one UV unit, which is 2 x 2 texture pixels. Only teeth and cut-out edges use single texture pixels.
- **5 to 8 flat tones per material, dark to light, and the hue shifts along the way.** Spinosaurus coat: cool grey `(66, 71, 80)` to warm sand `(180, 165, 122)`. Utahraptor coat: dark red-brown `(118, 48, 34)` to bright orange `(232, 146, 54)`. All of the Spinosaurus uses 47 colors.
- **Calm areas and few details.** The first Spinosaurus skin had the same scale pattern everywhere and looked like cobblestone. Now scales sit only on neck, spine, shoulder and upper thigh and fade out. Flanks, limbs and tail stay quiet.
- **Light follows the anatomy, not the boxes.** Bright on top of shoulder, thigh and back. Dark under each muscle, behind the arms, in front of the thighs and under the tail. This also hides box edges.
- **Patterns run on across every box.** Paint by position in 3D, never face by face. A stripe that stops at an edge is the most visible mistake there is, and it also shows on the faces you do not see from the side.
- The line between upper and lower coat is one clean, gently wavy line from jaw to tail tip. No cream islands behind arms or legs.
- Stripes are few, broad wedges with a rhythm, long and short ones taking turns, and they reach onto thighs, calves and arms.
- One strong accent carries the animal: red feathers, orange sail.
- Feathers and sails need big shapes. Too many fine lines look like fur.
- Face: an iris of only a few skin pixels in a dark rim, slit pupil, one glint. Dark nostril, pale lip line, dark red mouth, pink tongue. **Everything on the center line is exactly mirrored,** front teeth above all.

### Color regions

- Six regions with the same meaning wherever possible: 1 upper coat, 2 lower coat, 3 pattern, 4 what makes him special, 5 eyes, 6 claws and teeth. Colors for the map are in the [README](../README.md#colors).
- Decide the region of a pixel in the moment you paint it. Splitting a finished texture by color went wrong on the Tyrannosaurus, because his stripes and back share dark tones.
- **The game only keeps the lightness of a region.** So contrast has to be in lightness, not in hue. A fade from grey to orange inside one region becomes one color. The foot of the Spinosaurus' sail belongs to the coat for that reason, with tongues that rise into the sail.
- Keep the pattern's tones close together, so it stays one clear color.
- Mouth, tongue, gums, pupil and nostril belong to no region.
- **Hardest test:** dark brown coat (`UMBER`), white pattern, teal accent, from all sides. Every pixel in the wrong region jumps out. Also test a grey, a sand-colored and a nearly black one.
- Choose the default color so that shading and pattern still show. `SLATE` swallowed them on the Spinosaurus, `GREY` did not.

### Rounds

At least four, each with close-ups of the head, open mouth, shoulder, thigh edge, belly line, tail from behind and hands. The last one stands next to the Utahraptor. If he looks duller there, he is not done.

## Animations

Names, lengths and key moments are fixed, because all species share the code. The full table is in `spinosaurus_contract.md` in the tools folder. The most important moments:

| Animation | Moment |
|---|---|
| `walk`, `run` | Start as the right foot lands, one cycle is a right and a left step |
| `roar` | Sound at 0.55 s |
| `bite`, `bite_low` | Jaws arrive at 0.40 s and are shut at 0.55 s |
| `bite_run` | Jaws arrive at 0.30 s and are shut at 0.45 s; no root, body or leg bones |
| `fall` | Body hits the ground at 1.55 s, ends in the first pose of `sleep` |
| `wake` | Starts in the first pose of `sleep`, ends standing |

- **Weight:** something moves before every strike, overshoots and settles after it. The tail balances with a delay.
- Feet stay planted: less than half a pixel of sliding and floating.
- **Joints bend like real ones.** Knees point forward and heels are off the ground. Hands on the ground point forward with the palm down, and a wrist bends 80 degrees at most.
- Bones turn the short way. The Spinosaurus' hand once spun 245 degrees in half a second because an angle jumped from -248 to -3. Check the real rotation between keys, not only the numbers.
- `wake` is a favorite: roll onto the belly, rest, hips and tail first, head last.
- Use the special parts: the Spinosaurus spreads his arms when he roars.
- Every species also needs `swim` and `swim_idle`.
- The neck must not hit the rider in any animation he can be ridden in. Test it with the saddle and a seated player.
- Look at contact sheets from the side and three quarters, and close-ups of hands and feet through all of `fall` and `wake`.

## Saddle

- A model of its own with bones named like the dinosaur's. Straps go around the body, follow its steps and never float.
- Its own character: the Spinosaurus has rope, shells, a bone handle and a river-blue blanket.
- It must stand out on light and dark coats. Its item icon shows the same colors.

## Handing over

- Files go to the repo as the README says. Also save the Blockbench file, texture and region map to `C:\Users\Axt_e\Documents\Blockbench-models` with `dino_tools.py bbmodel <name>`. Never overwrite a file there that you did not make.
- Give the code these numbers: strides in blocks per cycle, water line, seat point, height when lying down, and reach and height of every bite.
- Suggest wild colors with weights for each region, the default first.

## Next: Triceratops

- **Size:** 16.2 blocks from beak to tail, so 259 pixels. He is much shorter than the Spinosaurus but should feel heavier: low, wide and massive.
- **Silhouette:** the frill and three horns. The two brow horns are long and sweep forward, the nose horn is short, and the beak hooks down.
- **He walks on four legs.** The Pteranodon does too, so start from `ptera/animate_pteranodon.py`. The game's foot placement (`FootPlanter`) only bends the hind legs, so check the front feet on slopes.
- **Keep him from becoming a box with legs.** Barrel-shaped belly, high hips, strong shoulders, legs with real muscles, short tail that tapers.
- **Head and neck:** horns and frill must not go through the back or the rider when he lifts his head. Test every head pose with the frill first, because it decides how far the neck can bend.
- **Seat:** behind the frill, with enough room to look over it.
- **Suggested regions:** 1 upper coat, 2 lower coat, 3 pattern, 4 frill, 5 eyes, 6 horns, beak and claws. A pattern on the frill is his chance for the strong accent.
- **Attacks:** `bite`, `bite_low` and `bite_run` keep their names and moments, but he strikes with his horns. The horn tips arrive when the jaws would.
- **To decide with the owner:** he is the first plant eater. How he defends himself, whether he lives in herds, what he eats and how he is tamed are still open.
