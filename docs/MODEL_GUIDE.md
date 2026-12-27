# Making a dinosaur model

How to make a dinosaur that is as good as the **Utahraptor**, the **Spinosaurus** and the **Triceratops**. Those three are the quality bar: every new one stands next to them before it counts as finished. Ideas for the next ones are in [the last section](#the-next-ones).

The technical rules (file formats, required bones, color regions, animation names) are in the [README](../README.md). Sizes are in [ANIMALS.md](ANIMALS.md). How to get a finished model into the game is in [CODE_GUIDE.md](CODE_GUIDE.md).

## Before you start

- **The owner sends a reference picture with every request.** Wait for it, and do not start from a picture you found yourself. Look at it again before each round.
- **Read the size in [ANIMALS.md](ANIMALS.md).** 16 pixels are one block. Changing the size later means building the model again.
- **Work in this order, and stop after each step marked with ✋ until the owner has seen it:**
  1. Shape, unpainted, in Blockbench ✋
  2. Paint and color regions ✋
  3. Animations ✋
  4. Saddle, shape and paint in one go ✋ He does not need to see it unpainted.
  5. Code, then he tries it in the game ✋
  6. Commit and push, only when he says so
- **The shape has to be right before anything else.** The Spinosaurus was painted first and reshaped after, so the skin had to be made twice.
- **Agree on the behavior while you animate, not after.** What he does when he attacks, whether he lives in groups and what makes him special decide which animations he needs. Offer one clear idea with numbers, and let the owner change it.
- He likes to watch in Blockbench, so update the open project after every round. Never use his mouse, keyboard or window focus, never open dialogs, and leave his other tabs alone.
- **Show the shape, the paint and the animations.** Animations as GIFs, side and three quarters in one picture.
- **He looks at your pictures while you are still working** and spots things at once: the thick neck of the Smilodon, its elbows, a notch behind the head of the mammoth, a head that stands still.
- Name weak spots yourself when you show something. He sees them anyway.
- Write to him in simple words: what he can look at, what is weak, and what you need from him next.

## Tools

They live in `C:\Users\Axt_e\Documents\Blockbench-models\tools`, outside the repo.

| File | What it does |
|---|---|
| `build_spinosaurus.py`, `utahraptor/build_utahraptor.py` | Build the model from a table of bones and cubes, pack the UV, run the checks, draw previews. Copy one as the start for a new species. |
| `paint_spinosaurus.py`, `paint_utahraptor.py` | Paint the texture and the region map, with checks and previews. |
| `animate_spinosaurus.py`, `animate_utahraptor.py`, `raptor_rig.py` | Animations with leg IK, contact sheets and checks. |
| `build_triceratops.py`, `paint_triceratops.py`, `animate_triceratops.py` | The shortest ones, because they import the parts of the Spinosaurus scripts that do not depend on the animal. **Start from these for anything on four legs**, and look at how they set the `kit` values before using it. |
| `build_parasaurolophus.py`, `paint_parasaurolophus.py`, `animate_parasaurolophus.py` | On top of those of the Triceratops. Start from these for anything that walks on four legs and runs on two. |
| `build_ankylosaurus.py`, `paint_ankylosaurus.py`, `animate_ankylosaurus.py` | The ones to start from for something low, wide and covered in spikes. |
| `build_`, `paint_pteranodon.py`, `wounds_pteranodon.py`, `build_pteranodon_saddle.py`, `icons_pteranodon.py` | The Pteranodon, who flies. The skin of his wings is made of strips that slide over each other like a fan, and `build_pteranodon.py` works out their tracks for every animation. His first scripts, also those of his animations, are in `ptera/`. |
| `build_*_saddle.py`, `paint_*_saddle.py` | Saddles. The Ankylosaurus' ones have wood, wicker, ores and glass. |
| `build_`, `paint_tyrannosaurus.py`, `build_`, `paint_tyrannosaurus_saddle.py` | A new body on the old bones, so that all animations go on working: only stepped boxes along one line of back and belly, stripes painted along that line. |
| `build_nest.py` | The three nests: shape, paint, egg colors, Blockbench files and pictures in one script. Not an animal, but a good start for other things in the world. |
| `build_`, `paint_`, `animate_pulmonoscorpius.py`, `build_`, `paint_pulmonoscorpius_saddle.py` | Eight legs, claws and a tail that reaches over the rider. |
| `build_`, `paint_`, `animate_compsognathus.py`, `build_`, `paint_compsognathus_saddle.py`, `paint_images_compsognathus.py` | A tiny animal with a basket. |
| `build_`, `paint_`, `animate_smilodon.py`, `build_`, `paint_smilodon_saddle.py`, `paint_images_smilodon.py` | A furry mammal with a gallop and a pounce. |
| `build_`, `paint_`, `animate_mammoth.py`, `build_`, `paint_mammoth_saddle.py` | Very big, with a trunk, long hair that can be shorn and two riders. |
| `smilo_joints.py`, `mam_joints.py` | List every leg joint that bends the wrong way, for cats and for elephants. |
| `mam_rig.py` | Curves, solved legs, trunk, hair that swings late, two riders and carried things. |
| `mam_anim_check.py` | Checks the written animation file: joints, feet, ground, seams, riders, speed of turns. |
| `scorp_rig.py` | Curves, poses, legs, claws, tail and the seated player. |
| `scorp_tail.py` | Solves the tail so that it clears the rider. |
| `scorp_film.py` | Reads the animation file back, checks it, draws contact sheets and GIFs. |
| `build_`, `paint_`, `animate_megaloceros.py`, `build_`, `paint_megaloceros_saddle.py`, `paint_images_megaloceros.py` | A deer with antlers: two sexes from one model, calf spots and velvet as layers. |
| `build_`, `paint_`, `animate_brachiosaurus.py`, `build_`, `paint_brachiosaurus_saddle.py` | A giant with a long neck that follows late, and a platform with seats and stations. |
| `build_`, `paint_`, `animate_deinosuchus.py`, `build_`, `paint_deinosuchus_saddle.py` | Sprawling legs, long jaws with prey, a death roll and a water line. |
| `mega_joints.py` | Lists every leg joint of a deer that bends the wrong way. |
| `mega_anim_gaps.py` | Looks for holes and flicker in the middle of the animations. |
| `saddle_canvas.py` | Paints every side of every box as a picture of its own, with materials and the shadows of the other boxes. For what players see from one block away. |
| `debug_view.py` | Gives every cube its own color, to find the one that sticks out. Set up for the Brachiosaurus. |
| `build_`, `paint_`, `animate_dodo.py`, `rig_dodo.py`, `images_dodo.py`, `images_anim_dodo.py`, `check_anim_dodo.py`, `icons_dodo.py` | A [small simple animal](#small-simple-animals), without color regions and wounds yet. |
| `stage.py` | Draws several models, dummies and a floor in one scene. |
| `quiet.py` | Imported first, it gives a script low priority and one thread, and `only_one()` stops a second run. For work while the owner plays. |
| `baby_test.py` | Checks and photographs the babies of any species in the game, see [BABY_GUIDE.md](BABY_GUIDE.md). |
| `paint_wounds.py` | Paints the wound map of a species from its finished model and skin. Nothing to change for a new one except its colors in `LOOKS`, unless it needs [wounds of its own](#wounds). |
| `preview_tex.py` | Draws a model from any side, in any pose, tinted like in the game. |
| `dino_tools.py` | Blockbench files, a sheet with the finished look, frames of an animation, a flicker check. Run it without arguments for help. |
| `spinosaurus_contract.md` | Length and key moments of every animation. |
| `server_test.py`, `client_show.py` | Test servers, and a client on a hidden desktop for screenshots, see [CODE_GUIDE.md](CODE_GUIDE.md#testing). |
| `utahraptor/` | All scripts for the body of the Utahraptor, his coat, saddle, wounds and pictures. The older ones with his name in the folder above are only the kit of other species. |
| `examples/` | References and finished pictures to compare with. |

The older build, paint and animate scripts write straight into the repo. In a copy, change the species name in every path first. With `images` as argument they also draw previews. A full run takes 30 to 60 seconds.

**Do not run the scripts of the Pulmonoscorpius, Compsognathus, Smilodon, mammoth, Megaloceros, Brachiosaurus, Deinosuchus and Dodo from the tools folder:** with the kit files there they would write into the repo or a wrong folder. Put a copy into a folder `<name> previews\scripts` with an `assets` folder next to it, together with the other scripts and `.json` files it imports. Take the kit files (`build_spinosaurus.py`, `build_utahraptor.py`, `paint_spinosaurus.py`, `raptor_rig.py`, `preview_tex.py`, `scene.py`) from the animal's own scripts folder, not from tools: theirs point into `assets`, and `preview_tex.py` knows the newer colors.

For Blockbench there is an MCP server at `http://localhost:3000/bb-mcp` while the app is open. Send pictures as `data:image/png;base64,...`, because a file path makes Blockbench ask for permission. Create the new texture before you delete the old one, so the model is never without a skin.

## Shape

### What makes the good ones good

- **A silhouette you recognize at once.** Look at it in one flat color from the side. The Utahraptor has an upright S-shaped neck, a deep chest and a tucked belly. The Spinosaurus has his sail, long snout and heavy front.
- **The neck fills the space between jaw and chest.** The upper line from head over neck to the hump is one soft wave. Lay your outline over the reference.
- **Nothing is a tube.** This was the biggest mistake on the first Spinosaurus: neck, trunk and tail were equally thick, and the arms were straight planks. Every part changes its thickness along its length:
  - Trunk: deepest behind the arms, belly line rising to the hips, waist narrower than shoulders and hips.
  - Tail: every step smaller than the one before, in width and height, down to a slender tip.
  - Limbs: thick muscle near the body, narrow joint, thick muscle again, slim wrist or ankle. The front view tapers too.
- **Stepped boxes make round shapes.** A core box plus thinner boxes on back, belly and sides reads as a barrel. One big box reads as a box.
  - **Every body is built this way,** also when an old model is reworked. No octagonal cross-sections and no turned boards for trunk, neck and tail: the owner wants all animals to look as if they came from one hand.
  - Boxes are tilted forward and backward, for the lines of back and belly. Turned round the long axis are only small details, like the corners of a snout.
  - A big thigh or a throat needs the same care: two or three steps that get narrower towards the knee, two or three calm folds. One large rectangle reads as a board, many thin boxes side by side as slats.
- **Limbs grow out of the body.** Shoulder and hip pieces overlap the trunk. The elbow is bent and sits behind the shoulder.
- **Measure limbs in the reference,** joint to joint, and convert them to pixels. Guessing made the Spinosaurus' arms far too short.
- **Hands and feet are finished parts:** separate fingers and toes, slightly curled, with claws in two pieces that hook down.
- **The head decides.** Different heights for snout, brow and skull, a strong jaw muscle, a lower jaw with its own shape. From the front it must not be flat. A cat must not turn into a bear: ears low and far out, a flat wide skull and a nose that is part of the snout.

### Rules

- Whole numbers for cube sizes, box UV, rotate bones and never single cubes. `right_` bones are mirrored to `left_`. Both words stand at the start of a name, because the code only cuts them off there.
- **Bones that only the code or a saddle needs are in the model from the start, without cubes** (`pack` and `pack_lantern` of the Doedicurus). Once the coder has the files, no bone is renamed.
- **Teeth are flat planes** cut out by transparency. No 3D tooth cubes, also not in front and not for the canines of a giant: the owner on the Tyrannosaurus: "canines are boxes, that's a big no." Canines are longer than their neighbours, curved backwards and pointed. If they look too thin from the front, a second plane stands across. Only the Deinosuchus and the sabers of the Smilodon are older than this rule and stay as they are. Short and long ones take turns, an even row looks like a comb. Feathers, sails and fins are flat or thin and cut out the same way.
- Eyelids are separate cubes that hide inside the head and slide over the eye. Without them he cannot sleep.
- **A long mouth needs a cheek membrane:** a flat red plane per side in the bone `jaw`, inside the skull while the mouth is shut, stretched across the corner when it opens. Without it you look straight through the head.
- **A plant eater opens only the front of the mouth,** also one with a beak. Behind it is closed cheek. The owner on the deer: "opens only the tip", and on the Pachycephalosaurus: "the pachy jaw is too long, opens from the back of the head."
  - The corner of the mouth is in front of the eye, at most 40% of the way from the tip to the back of the head.
  - `jaw` is short, only lower lip or beak and chin, with its joint hidden in the cheek. Everything behind belongs to `head`, and the lower edge of the skull stays where it is. A painted mouth line may go on further back.
  - Chewing is 5 to 10 degrees, calling at most 20 (the mammoth trumpets with 26). Inside a dark mouth and a small tongue, no hole to the throat, no gap to the cheek. Mammals have no upper front teeth.
  - See `examples/pachy_mouth.png` and `examples/mega_mouth.png`, and check every `eat` you copy: the one of the Smilodon opens wide.
- The seat: a flat place on the back, at least as wide as a player, in front of or away from sails and feathers. Test it with a player-sized dummy and remove the dummy before showing the model.
- **Whatever has to reach over the rider is solved with that dummy before you refine anything.** For the sting of the scorpion that meant tail length, body tilt and lunge together.
- **Tiny animals** are shown at scale 0.5 with finer pixels. Give them a bigger head than the skeleton has, and few clear shapes.
- **What can disappear in the game** (long hair that is shorn, things in a basket) sits in bones of its own with a common name (`hair_`, `basket_bone`), and what lies below is complete and painted.
- **Long hair is clumps of different lengths that come out from under a step,** never a blanket with an edge.
- No flickering: nearly parallel faces at least 0.12 pixels apart, also with every joint turned by 10 degrees.
- **A flat, level cube shows its first rectangle in the game** (`up` in the texture), and `up` and `down` run the same way: the first row is the rear end, the last row the front. Paint both as equal copies, not flipped, or Blockbench shows both outlines on top of each other. Ours were flipped at first, and the preview had the same mistake, so the feathers of the Utahraptor and the wing skins of the Pteranodon sat back to front in the game and nobody noticed.
- **The root of a tail has to run into the hips in small curved steps,** seen from the side, from above and from below. A tail that starts at a hard corner is the first thing the owner sees. Extra boxes that reach back under the hips do it.
- **Horns are blades, not stepped pyramids:** thin from the front, long from the side, a chain of boxes that bend further with every step.
- **Big plates are built from slats in one plane,** with a leaf as their outline. Plates that touch the rider lean aside in a pose of their own, only those, and not too far.
- No gaps at neck, hips and tail when they bend.
- **Whatever sticks out of the head decides how far the neck can bend.** Turn the head into every pose he will need, with the back and a seated rider in place, before you paint. The Triceratops' build script does that for his frill and horns.
- On four legs: elbows point backwards and knees forward, the hip joints sit a bit higher than the shoulders, and all four soles are at y = 0. Low, wide and with a belly made of nested boxes reads as heavy.

### Two sexes in one model

The game hides and scales bones. See `examples/mega_sexes.png`.

- **What only the male has sits in bones with a common name** (`antler*`, `mane_*`). Without them the head and neck are complete, with no stumps or holes.
- The female also gets sizes for single bones (slimmer neck, smaller head, bigger ears and eyes) and a smaller scale. A size is passed on to the children of a bone, see [BABY_GUIDE.md](BABY_GUIDE.md).
- A low cap that everybody has lies under what only one wears (`dome_low` under `dome_male`), so it can be hidden or scaled at any time.
- What falls off leaves a base behind (`antler_base`). Growing back is scaling the first bone of each antler.
- **What only some have is a see-through texture over the skin,** not part of it: the spots of a calf, the velvet on growing antlers.
- Show stag, shed stag, hind and calf side by side, and check saddle, wounds and animations on each.

### Giants

- **The texture sets the limit.** The Brachiosaurus has 1024 x 1024 UV and one texture pixel per unit, so his skin pixels are as big as those of the others. Build the trunk from few large boxes that hide little of each other.
- **A plain body is one dull wall from far away.** Lighten the default coat, shade clearly from a dark back to a pale belly, and add large soft blotches in two sizes that show from 40 blocks.
- **Wrinkles are long, curved, branching lines** with a light edge below, few of them, dense only at the joints. Short ones look like dashed lines.
- **A long neck has many bones.** The game turns only three of them unless the species lists more (`neckBones()`).
- **The flank is one deep barrel:** the rib faces at one angle with even overlaps, shoulder and thigh with two or three steps at the top. Separate slabs look like armor plates, and a small square on a bigger one like a target.
- **Two rivals have to look equal.** Put them next to each other before teeth and paint. The Deinosuchus got a wider body, a longer head than in the drawing and scale 1.2 to stand up to the Spinosaurus (`examples/deino_paint_light.png`). A scale changes every number in blocks.

### An animal that rolls up

- **Solve the ball first,** together with the rider and the saddle (`examples/doedi_ball.png`).
- Pieces inside the shell close the ball (`ball_*`). A dark lining and the ring of the tail fill the groove, so it is no pit.
- What would stick out of the ball hangs on a few bones that sink into the shell and are hidden. Only flat girths stay.

### Small simple animals

What replaces an animal of vanilla is small and simple, like the Dodo with 43 cubes and a 128 x 64 UV. It still has to look as if it belongs to the dinosaurs, and it has color regions, hit regions and wounds like [every animal](CODE_GUIDE.md#an-animal-is-finished-when). Character comes from a few funny moves: the Dodo stares, trips over his own feet and dances.

### How big the finished ones are

| | Length in pixels | Bones | Cubes | UV size | Texture |
|---|---|---|---|---|---|
| Utahraptor | 193 with tail feathers (shown at scale 0.7) | 161 | 240 | 512 x 256 | 1024 x 512 |
| Spinosaurus | 433 | 81 | 179 | 512 x 1024 | 1024 x 2048 |
| Tyrannosaurus | 366 | 125 | 253 | 512 x 1024 | 1024 x 2048 |
| Triceratops | 257, and 28 more for the horns | 104 | 200 | 512 x 1024 | 1024 x 2048 |
| Parasaurolophus | 229 (shown at scale 0.7) | 72 | 136 | 512 x 512 | 1024 x 1024 |
| Ankylosaurus | 243 | 98 | 336 | 512 x 1024 | 1024 x 2048 |
| Pulmonoscorpius | 102 with the tail curled over him (shown at scale 0.7) | 88 | 199 | 256 x 256 | 512 x 512 |
| Compsognathus | 65 (shown at scale 0.5) | 56 | 91 | 128 x 128 | 256 x 256 |
| Smilodon | 106 (shown at scale 0.7) | 91 | 160 | 256 x 512 | 512 x 1024 |
| Woolly mammoth | 176 with the tusks, shoulder 91 | 126 | 233 | 512 x 1024 | 1024 x 2048 |
| Megaloceros | 108, antlers 132 wide (shown at scale 0.7) | 125 | 210 | 512 x 512 | 1024 x 1024 |
| Megalodon | 400 | 177 | 233 | 512 x 1280 | 1024 x 2560 |
| Mosasaurus | 399 | 153 | 299 | 512 x 1280 | 1024 x 2560 |
| Elasmosaurus | 315 | 129 | 262 | 512 x 1024 | 1024 x 2048 |
| Dunkleosteus | 194 (shown at scale 0.7) | 104 | 223 | 512 x 512 | 1024 x 1024 |
| Ichthyosaurus | 131 (shown at scale 0.7) | 92 | 173 | 256 x 512 | 512 x 1024 |
| Archelon | 201, flippers 216 wide (shown at scale 0.77) | 162 | 226 | 512 x 1024 | 1024 x 2048 |
| Brachiosaurus | 531 | 77 | 279 | 1024 x 1024 | 1024 x 1024 |
| Quetzalcoatlus | 322 from wing tip to wing tip, 166 high | 127 | 244 | 512 x 512 | 1024 x 1024 |
| Pachycephalosaurus | 194 (shown at scale 0.7) | 105 | 205 | 512 x 512 | 1024 x 1024 |
| Doedicurus | 94 (shown at scale 0.7) | 98 | 183 | 256 x 512 | 512 x 1024 |
| Deinosuchus | 323 (shown at scale 1.2) | 125 | 304 | 512 x 1024 | 1024 x 2048 |
| Pachycephalosaurus | 194 (shown at scale 0.7) | 105 | 205 | 512 x 512 | 1024 x 1024 |
| Pteranodon | 101, wings 213 wide | 100 | 221 | 256 x 512 | 512 x 1024 |
| Quetzalcoatlus | 154, wings 322 wide | 127 | 244 | 512 x 512 | 1024 x 1024 |
| Doedicurus | 94 (shown at scale 0.7) | 98 | 183 | 256 x 512 | 512 x 1024 |
| Dodo | 32 (shown at scale 0.7) | 38 | 43 | 128 x 64 | 256 x 128 |
| The ten [small animals](../README.md#small-animals) | 16 to 37 (shown at 0.4 to 0.6) | 16 to 47 | 12 to 45 | 32 x 32 to 128 x 64 | 64 x 64 to 256 x 128 |

More cubes are fine where they carry shape: body, limbs, head. Save them on large flat parts.

### Check before showing

Side, front, top, three quarters from front and back, close-ups of head, arms and legs, next to the Utahraptor and the Spinosaurus at the same height. Then ask: do these come from the same careful artist? `examples/scorp_painted_compare.png` and `examples/compy_painted_sheet.png` show how.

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
- **Red bands on the body look like wounds.** They did on the Ankylosaurus, so his bands are dark brown and only head and tail are red.
- **The game lights whatever points up twice as much as flanks, and Blockbench does not show that.** Where a cube sticks out of the next one by less than about 3 pixels, its edge becomes a bright line. `draw_tex(..., light="game")` in `preview_tex.py` has exactly the light of the game, so look at every finished skin with it. `darken_steps` in `paint_parasaurolophus.py` gives those edges darker shades: half as light as the flank next to them. The Stegosaurus and the Allosaurus looked fine in our pictures and had a grid of lines all over in the game.
  - Its two lamps stand in the north and in the south. Whoever looks to the east has bright flanks and a dark front. If you darken edges that look forward as much as it takes for somebody who looks to the south, they are black lines all over him as soon as he turns. So darken those only a little, and look at him turned by 0, 45 and 90 degrees (`game_light` in `paint_tyrannosaurus.py`).
- Feathers and sails need big shapes. Too many fine lines look like fur.
- **No small rings, rosettes, thin zigzags or lone dark squares.** At this size they look like letters or like missing pixels.
- **Fur is long locks,** each in one flat tone and running over all boxes, neighbours one step apart, with a few dark gap lines as long as a lock. Many small dashes look like tree bark, short equal lines like cuts. The mammoth took three rounds (`examples/mam_painted_rounds.png`).
- **Spots are irregular blotches of 2 to 5 pixels in loose diagonal rows,** never bars in a row or single squares. White paws and masks need an uneven edge, or they look like socks and caps.
- **A sheen or glow needs big areas,** one per plate. Along edges it falls apart into dots.
- **Scales and plates in an even grid look like a brick wall.** Shift the rows, vary the widths, round the corners and let them get smaller towards belly and legs. Belly plates are wide bands with seams between the rows.
- **The plates of a shell are a honeycomb:** about 5 px with clipped corners, joints of 1 px only a little darker, each lit at its upper left. Light and shadow go over the whole dome, not stone by stone, and the shadows are a warm red-brown, not olive.
- Nostrils sit on the sides of the snout. Dark ones on top look like a second pair of eyes.
- Face: an iris of only a few skin pixels in a dark rim, slit pupil, one glint. Dark nostril, pale lip line, dark red mouth, pink tongue. **Everything on the center line is exactly mirrored,** front teeth above all.

### Color regions

- Six regions with the same meaning wherever possible: 1 upper coat, 2 lower coat, 3 pattern, 4 what makes him special, 5 eyes, 6 claws and teeth. Colors for the map are in the [README](../README.md#colors).
- Decide the region of a pixel in the moment you paint it. Splitting a finished texture by color went wrong on the Tyrannosaurus, because his stripes and back share dark tones.
- **The game only keeps the lightness of a region,** so a region has one hue. Contrast has to be in lightness, and a fade from grey to orange inside one region becomes one color. The foot of the Spinosaurus' sail belongs to the coat for that reason, with tongues that rise into the sail. What needs its own hues gets no region (antlers, the dome of the Pachycephalosaurus).
- **Only the lightest tone of a region gets the exact color.** Put the main tone at 85 to 90 percent of it, otherwise the animal looks darker than the color you chose. Judge tinted pictures (`tint` in `preview_tex.py`), not the painted file.
- **In the shade of the game `SAND` turns olive and `IVORY` grey.** `FAWN` and `CHESTNUT` stay warm. The tusks of the mammoth belong to no region, so they keep their painted ivory.
- Keep the pattern's tones close together, so it stays one clear color.
- Mouth, tongue, gums, pupil and nostril belong to no region.
- **Hardest test:** dark brown coat (`UMBER`), white pattern, teal accent, from all sides. Every pixel in the wrong region jumps out. Also test a grey, a sand-colored and a nearly black one.
- Choose the default color so that shading and pattern still show. `SLATE` swallowed them on the Spinosaurus, `GREY` did not.

### Wounds

Every species needs a wound map, see the [README](../README.md#wounds). Run `paint_wounds.py <species> images` once shape and skin are final, and again after every change to either, because the map uses the same places in the texture. Then look at all steps from both sides. What made the first ones look good:

- **Parts that share one skin all get the same wound.** One hit on a spike of the Ankylosaurus showed on all of them, so the script leaves out every bone with `armor` in its name. Name spikes and plates like that.
- **Few big wounds instead of many small ones**, and each as big as the body is thick there. Small ones look like stickers.
- Blood runs straight down over every edge, dark with a brighter drop at the end. That makes the difference between hurt and nearly dead.
- A dark rim around every wound keeps it visible on red coats.
- None on feet and on the tip of the tail, and both flanks get their share. Left and right limbs share their skin, so a wound there shows on both.

Some need wounds of their own: armor chips, cracks and bleeds blue-green (Pulmonoscorpius), a tiny animal gets 5 to 7 wounds set by hand (Compsognathus), and what can be shorn needs every wound on the hair and on the skin below (mammoth). Set them by hand too where the shared script makes square patches (Deinosuchus) or a saddle hides the back (Brachiosaurus). These and the ones of the Smilodon and Megaloceros are in that animal's scripts folder, as `wounds_<name>.py` or in its own `paint_wounds.py`. Run them there: the shared `paint_wounds.py` does not know them.

### Rounds

At least four, each with close-ups of the head, open mouth, shoulder, thigh edge, belly line, tail from behind and hands, and a look from 5, 10 and 20 blocks away. The last one stands next to the Utahraptor. If he looks duller there, he is not done.

## Animations

Names, lengths and key moments are fixed, because all species share the code. The full table is in `spinosaurus_contract.md` in the tools folder. The most important moments:

| Animation | Moment |
|---|---|
| `walk`, `run` | Start as the right foot lands, one cycle is a right and a left step |
| `roar` | Sound at 0.55 s |
| `bite`, `bite_low` | Jaws arrive at 0.40 s and are shut at 0.55 s |
| `bite_run` | Jaws arrive at 0.30 s and are shut at 0.45 s; no root, body or leg bones |
| `uppercut` and other attacks of plant eaters | Hit from 0.40 s to 0.55 s, on the run from 0.30 s to 0.45 s, see below |
| `fall` | Body hits the ground at 1.55 s, ends in the first pose of `sleep` |
| `wake` | Starts in the first pose of `sleep`, ends standing |

- **Plant eaters do not bite.** Attack plays a move of their own that uses what makes them special: the Triceratops and the stag of the Megaloceros an uppercut, the hind a kick with her front hoofs, the Parasaurolophus a kick and a tail whip, the Brachiosaurus a sweep of his neck, a tail whip and a stomp, the Ankylosaurus a spin that ends in a tail whip, the Pachycephalosaurus a headbutt. They have no `bite`, `bite_low` and `bite_run`.
- **Look up which animation the code plays for an action:** `BROWSE` plays `graze`, which for most is eating from treetops.
- **For everything that moves, draw a reference of the real motion next to yours, phase by phase.** For the gallop of the Smilodon that was a running cheetah (`examples/smilo_anim_run_ref.png`).
- **Head and neck work with every step,** forward and back as well: the snout moves about half to two thirds as much as the shoulder, 0.05 s later. Draw the paths of both as lines. A head at one height looks nailed to the air. Only while sneaking it stays locked on the target.
- **A gallop has six phases.** Left and right are never in the same place, there are two moments in the air, the back bends, and in the flight all legs are nearly level.
- **Weight:** something moves before every strike, overshoots and settles after it. The tail balances with a delay. On heavy animals shoulder, head, tusks, trunk and ears sink one after another.
- **Passing out is a collapse, not a trick.** It needs a visible first second: something sinks and he staggers. Then the legs give way and it drops where it stands. The Chimerarachne first rolled onto her back with curled legs, as dead spiders do, and rolled over again to wake up. The owner found that unnatural.
- Feet stay planted: less than half a pixel of sliding and floating.
- **Joints bend like real ones.** Knees point forward and heels are off the ground. Hands on the ground point forward with the palm down, and a wrist bends 80 degrees at most. On the front legs of mammals the elbow points back, the lower leg folds forward and the wrist bends back. A script that plants the feet can pick the wrong bend, so check the signed angle in every frame (`smilo_joints.py`, `mam_joints.py`).
- Bones turn the short way. The Spinosaurus' hand once spun 245 degrees in half a second because an angle jumped from -248 to -3. Check the real rotation between keys, not only the numbers.
- `wake` is a favorite: roll onto the belly, rest, hips and tail first, head last.
- Use the special parts: the Spinosaurus spreads his arms when he roars.
- Every species also needs `swim` and `swim_idle`.
- The neck must not hit the rider in any animation he can be ridden in. Test it with the saddle and a seated player.
- Look at contact sheets from the side and three quarters, and close-ups of hands and feet through all of `fall` and `wake`.
- **Give a special move its own animation.** The Triceratops does not just run with his head down, he charges in a gallop of his own (`charge`). It has a longer stride than the run and starts as the same foot lands, so the game can mix the two.
- **To turn him around, rotate `root` around y.** The game turns the dinosaur himself, so the animation has to end at exactly 180 degrees, and settle before it is over.
- What plays on top of walking or running (`uppercut_run`, `toss`, `groggy`, `eat`) must not touch trunk or legs.
- **An attack that has to work with a rider and on the run is tested in both early.** What cannot reach is left out.
- **Watch every fast move frame by frame, every 0.05 seconds, from the side and from straight above,** before the owner sees it. Eight still pictures hide the worst mistakes: the Stegosaurus' first tail whip swung out, bounced back halfway, stopped and swung out again, like a rubber band.
- **A strike has one wind-up, one blow, one overshoot and one calm way back.** List the turning points of the tail tip, the snout or the hand relative to `body`: anything more than that looks wrong. No holding still before the blow either.
- **What is long and heavy trails behind.** In a `spin` the body turns first, the tail drags behind it, up to 60 degrees and more, and only cracks past when the body brakes. If it runs ahead, it looks unnatural. The hit counts from 0.50 to 0.65 s in a `spin`, later than in the other attacks.
- **One big readable motion beats several small ones.** The uppercut goes down first, then all the way up with the front feet off the ground, and hits small and big targets alike. It is the owner's favorite.
- On four legs all four feet are solved, not only the hind ones. When the front of the body goes up, the hind feet have to carry it.
- **Prey in the mouth hangs rigid on `head`,** in the same place in every animation. Hold it across the jaws so that head and an arm stick out on one side and the legs on the other: everybody should see who it caught. Give the jaw angle for a player and for something as thick as a cow.
- **A roll turns `body` around z, never `root`,** with the joint on the long axis of the animal. Look at eight angles. It goes one way, and its parts (start, loop, end) meet at whole turns.
- **One water line for every animation in the water.** An animal that lurks shows only eyes, nostrils and a few plates.
- **A ball rolls about `body`,** one even turn that the game plays by the distance. The game leaves it only at a whole turn and does not fade into or out of it, so `curl` ends and `uncurl` begins in its first pose.
- **Folded wings:** an empty bone above each arm joint holds the resting rotation, or the arms jump. Wing tips arrive late, and the riders stay clear of the wings in every ridden move.
- **Two animals that move together** (stags locking antlers) play the same animation facing each other. Give the exact distance between them at the start, while locked and at the end, and how far to the side.

## Saddle

- A model of its own with bones named like the dinosaur's. Straps go around the body, follow its steps and never float.
- **One clear idea per animal, rich in detail:** several materials, woven patterns, worn edges. The owner on the first platform of the Brachiosaurus: it "lacks details". Compare with `examples/pachy_saddle_close.png` (a boxing ring), `examples/quetz_saddle_close.png` (the feathered serpent) and `examples/doedi_saddle_close.png` (a miner's pack).
- Its own character: the Spinosaurus has rope, shells, a bone handle and a river-blue blanket.
- **Never repeat a theme.** Taken so far: war (Triceratops), mining (Ankylosaurus), travel (Parasaurolophus, Argentavis), cave riding (Chimerarachne), hunting (Allosaurus), archery (Stegosaurus), poison brewing (Pulmonoscorpius), a thief's basket (Compsognathus), mountain climbing (Smilodon, `examples/smilo_saddle_close.png`), a lumberjack's bench for two (mammoth), a swamp fisher's seat with a lantern (Deinosuchus), a royal caparison with silver bells (Megaloceros), a travelling camp for four (Brachiosaurus), the feathered serpent he is named after, with a sun disc (Quetzalcoatlus), a boxing ring (Pachycephalosaurus), a cowboy's (Tyrannosaurus) a miner's pack with a lantern (Doedicurus), a pearl diver's (Ichthyosaurus), the island of a castaway (Archelon), a small sailing ship (Elasmosaurus), a sea king's throne with two lanterns (Mosasaurus) and a deep sea diver's with a copper helmet (Dunkleosteus). The Doedicurus carries the pack of a small miner on purpose, as the little one beside the Ankylosaurus.
- A sloping back needs a wedge under a level seat. If there is hair that can be shorn, test the saddle with and without it.
- It must stand out on light and dark coats. Its item icon shows the same colors.
- **Let the shape come from what he does.** The Triceratops charges, so he has a war saddle: a high backrest, horns to hold on to, footrests, shields and a roll of hay.
- The Ankylosaurus will mine, so he carries a lantern, a pickaxe and two baskets with ores. Things people know from the game are recognized at once.
- **Stitches and holes need room.** On a strap of 5 pixels they made it look like a ladder. Leave them for big faces.
- Each material has about five flat tones: his has wool, leather, iron, gold, hay and horn, 29 colors in total. One part carries the color, like his blanket, and the others stay calmer.
- **Riders on several bones** (Quetzalcoatlus): every seat hangs on the bone its rider sits on, so the saddle bends with the back.
- **Something he carries is a model of its own,** like the net of the Quetzalcoatlus: open at the top, stretched over the cargo by the game, with named rope points on his bones. Try the largest cargo and a small one.
- **Count a pattern out before you paint it.** Center it and make a whole number of repeats fit, or the last one is cut off. Look at what lies on top as well: the front buckle covers one of his golden horns.
- **Under about 12 pixels a face turns into a smiley.** His head on the shield did. Show one feature instead: now it is just three horns.
- Test the saddle in every pose he can be ridden in, not only standing: nothing floats, nothing goes through legs or frill, and the rider does not sink in.

### Saddles to live on

A platform that players walk on is seen from one block away, and so are the parts at a seat in first person. What made the one of the Brachiosaurus good (`examples/brachio_saddle_before_after.png`, `saddle_canvas.py`):

- **Materials apart in lightness and hue,** each with 5 to 7 tones, cool shadows and warm lights. All wood in one brown is one blob.
- **Shadows painted in** under seats, chests and railing, and light top edges.
- Every plank has its own tone, length and grain, with joints and nails. Calm like the planks of the game, no noise.
- Patterns run on over the borders of cubes. Each box has its own skin, so left and right differ.
- **Small things that tell a story** (a rug, sacks, a mug, a map, pennants), outside of the seats, the stations and the driver's view.
- Look at it from every seat, standing in the aisle and from the ground at 12 and 30 blocks, in the light of the game.
- **Seats and stations are bones with fixed names:** `seat_1` (the driver) to `seat_4`, `station_chest`, `station_crafting`, `station_furnace`, `station_bed`.
- **What shines in the dark** goes into a second picture, `<name>_saddle_glow.png`: only those pixels and their warm shine.

## Skeleton

**Every species also gets a skeleton,** once its shape is final. The museum stand shows it, which comes with the zoo. The tools are in `C:\Users\Axt_e\Documents\Blockbench-models\skeletons`, with a README and one short script per species. Copy the one that is built like yours.

- **Files:** `geo/entity/<species>_skeleton.geo.json` and `textures/entity/<species>_skeleton.png`. No animations, region map, wounds or saddle.
- **All bones of the living model are in it, with the same names, parents, pivots and resting rotation,** so every animation of the animal works as a pose. Tilted pieces hang on added bones called `<bone>_part_<n>`. If you change a bone of the living model, build the skeleton again.
- **The tool makes the body:** spine, ribs, hips, shoulders, legs, feet and the paint. All share one warm bone color.
- **By hand:** the skull with real openings and a jaw of its own, and what people recognize him by, like horns, plates, crest, sail or club. Compare it with a photo of a mounted skeleton.
- **Males and females:** what the game hides or scales for one sex stays on the bones with those names, and below it the skull is complete.
- **The Megalodon has only his jaws,** because a shark leaves little else. Scorpion and spider are the empty shell they shed.
- **Checks:** the script goes through his animations and looks for flicker, open joints, pieces under 1 px and feet off the ground. Then look at the picture beside the living one.

## Items and blocks

The owner's reference is Blockbench's [Minecraft Style Guide](https://blockbench.net/wiki/guides/minecraft-style-guide/). For icons, which are always 16 x 16:

- Shape first in one middle tone, then one highlight and one shadow, then the rest.
- Light from the top left, and the outline follows it: lighter there, darkest at the bottom right.
- **No stripes from light to dark** (banding, pancake shading) and no checkered patterns. Use a few patches where the shape has them. The first loot icons had both.
- Look at them at real size next to vanilla's items, in the inventory.

**Models in the world follow the dinosaurs, not the guide,** where the two disagree. The owner compared the eggs of the nests as one box, two boxes and seven stepped ones, and picked the seven. So stepped boxes for round shapes are right here too.

## Handing over

- Files go to the repo as the README says. Also save the Blockbench file, texture and region map to `C:\Users\Axt_e\Documents\Blockbench-models` with `dino_tools.py bbmodel <name>`. Never overwrite a file there that you did not make.
- **Write a handover file** with all numbers for the code: files and sizes, strides in blocks per cycle, water line, seat points, height when lying down, where the feet stand, every animation with its key moments, for every attack how far in front of the center and how high it hits and when, hit regions, a proposal for the baby and the egg, and what you have not tested. If the animal has them: what each sex hides and scales, the boxes of the stations and where a player stands, where prey or cargo sits, the distances of a pair and footfalls for dust and shaking. Good examples are `mega_handover.md` (sexes), `brachio_handover.md` (platform) and `deino_handover.md` (hunt), each in its `<name> previews` folder.
- Suggest wild colors with weights for each region, the default first.

## The Triceratops as an example

What the owner agreed to for the first plant eater, as a pattern for the others:

- He leaves everyone alone until somebody hurts him or his herd. Then the herd charges, at most two at a time, so it is dangerous but fair.
- He eats hay and vegetables, and is tamed by knocking him out like the others.
- His size has a price and a use: he is hard to steer at full speed and a wall dazes him, but he runs over everything smaller.
- What makes him special counts in a fight: horns and frill take half damage.
- Weak spots that are still there: his flanks are a bit flat, bigger spots look square where they cross a step, and the stripes on his hips are a little ragged.

## The next ones

The owner picks. These were suggested, and much of what they need is there already:

| Animal | What to build on |
|---|---|
| Carnotaurus | `Charge`, with a lighter body and quicker turns |
| Baryonyx | The swimming and fishing of the Spinosaurus |

Every species also has babies. They use the same model with other proportions, which takes no modeling, only a few numbers: [BABY_GUIDE.md](BABY_GUIDE.md). It helps if eyes and eyelids are bones of their own, and if a crest or horn is one chain of bones.
