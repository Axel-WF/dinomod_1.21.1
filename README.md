# DinoMod

Dinosaurs for Minecraft 1.21.1, on Fabric and NeoForge through Architectury.

Open problems are listed in [docs/KNOWN_ISSUES.md](docs/KNOWN_ISSUES.md).

## Run

```powershell
.\gradlew.bat :fabric:runClient
.\gradlew.bat :neoforge:runClient
```

## Build

```powershell
.\gradlew.bat build
```

Jars land in `fabric/build/libs` and `neoforge/build/libs`.

## Adding or editing a dinosaur model

Sources live in `blockbench/` as Bedrock Entity projects.

- Export with **File > Export > Export Bedrock Geometry** to `common/src/main/resources/assets/dinomod/geo/entity/<species>.geo.json`.
- Save the texture to `common/src/main/resources/assets/dinomod/textures/entity/<species>.png`.
- Use box UV, and rotate bones rather than single cubes.
- Every model needs the bones `root`, `body`, `neck_lower`, `neck_upper` and `head`, and on each side `left_`/`right_` `thigh`, `shin`, `metatarsus`, `foot` and `toe_middle`.
- Hitboxes are built from the model: the species' entity class lists which bones can be hit, and as which region. Press F3+B in-game to see them (red head, green body, yellow legs, blue tail).
- `DinosaurSpecies.load` in the entity class ties the model, hitboxes and animations together, with everything that depends on the size of the animal:
  - `Physique`: legs, water depths, how much space it takes lying down, how high it jumps, whether it breaks trees, and in its `Agility` how fast it turns, speeds up and brakes.
  - `DinosaurSounds`: every sound with its volume and pitch.
  - `Mount`: how it carries a rider, see [Riding](#riding).
  - `Pounce`: how far it leaps and what it can hold down. `null` if it does not leap.
  - `social`: whether it lives and hunts in packs.
- Lengths there are in blocks at scale 1, and the game multiplies them by the dinosaur's `scale` attribute. The Utahraptor's normal scale is 0.7, set in `createAttributes`, so his real lengths are divided by it in `UtahraptorEntity`. Speeds and step height are not scaled.

## Colors

Every dinosaur has up to six color regions. Paint the texture in full color, and add a region map of the same size that says what can change color:

- `textures/entity/<species>_regions.png` uses one plain color per region: 1 red `#FF0000`, 2 green `#00FF00`, 3 blue `#0000FF`, 4 yellow `#FFFF00`, 5 magenta `#FF00FF`, 6 cyan `#00FFFF`. Leave everything else transparent, and it keeps its painted color.
- The game takes the shading from the painted texture. The lightest scales of a region get the color itself, the others darker shades of it.
- The species' `ColorPalette` lists the colors each region has in the wild and how common they are. The first one is the default. `DinosaurColor` has all colors, including some that never appear in the wild.
- For the Tyrannosaurus: 1 upper coat, 2 lower coat, 3 stripes, 4 spikes and brows, 5 eyes, 6 claws and teeth.
- For the Utahraptor: 1 upper coat, 2 lower coat, 3 stripes, 4 feathers, 5 eyes, 6 claws and teeth.

Try them with `/dinomod color <targets> random` or `/dinomod color <targets> <region> <color>`.

## Animations

Animate in the same Blockbench project, then export with **Animation > Export Animations** to `common/src/main/resources/assets/dinomod/animations/entity/<species>.animation.json`.

- Needed: `animation.<species>.idle`, `walk`, `run`, `roar`, `bite`, `bite_low`, `bite_run`, `eat`, `fall`, `sleep`, `wake`, `stir`, `groggy`, `swim` and `swim_idle`. Species that leap also need `pounce`, `land` and `pin`.
- Only rotation and position keyframes with plain numbers work, linear or smooth. No scale, no Molang.
- Walk and run stay in place, and both start as the right foot lands. The species' `walkStride` and `runStride` say how many blocks one cycle covers; the game speeds the cycle up or down to match how fast the dinosaur really moves, and mixes from walk to run as he gets faster.
- In attacks, moving the `root` bone forward moves the dinosaur itself. The bites use this to lunge.
- Bites hurt whatever the head touches during the ticks listed in `DinosaurAction`.
- `bite_run` plays on top of the run, so leave out the `root`, `body` and leg bones.
- `fall` has to end, and `wake` has to start, in the first pose of `sleep`. Those three need a key for every bone that any walking or idle animation moves. Lying hitboxes are sized from that same pose.
- `stir` is added on top of `sleep` when he is about to wake up, and `groggy` on top of standing and walking when he is about to pass out.
- In `pounce` the feet leave the ground at 0.40 seconds, and the flying pose has to last until the end. The game moves the body and cuts the animation off when it lands. `land` and `pin` start in that flying pose. In `pin` the prey lies 1.2 blocks in front of the centre (at scale 1, like the model), and the jaws shut at 0.70, 1.50 and 2.30.
- `swim` and `swim_idle` replace the whole pose while the water carries him, `swim_idle` when he drifts. The species' `swimStride` says how many blocks one beat of the tail covers, to one side and back.
- The water has to reach the same height in both: `swimDepth` in `Physique`, measured from the feet of the standing model (114 pixels for the Tyrannosaurus, 41 for the Utahraptor). In water less deep than that he stands and walks.
- Species that jump also need `jump` and `jump_land`. `jump` is not played but picked by vertical speed: its start is leaving the ground, its middle the highest point, and its end coming down. It replaces the whole pose, also when falling off a ledge. `jump_land` is added on top after touching down.
- Eyelids (`left_eyelid`, `right_eyelid`) hide inside the head. To close them, move them 0.7 outwards and 4 down, or 1.25 down on the Utahraptor.
- `eat` only moves the jaw, because it plays both standing and lying down.
- F3+T reloads animations for looks. Hitboxes and lunges need a restart.

Watch one in-game with `/dinomod animate @e[type=dinomod:tyrannosaurus,limit=1,sort=nearest] roar` (or `bite`, `bite_low`, `bite_run`, and for the Utahraptor `pounce`, `land` and `pin`).

## Knocking out

- Torpor is hidden. Tranquilizer arrows add 30, doubled on the head and halved on the tail, and less when the bow is not fully drawn. At 900 the Tyrannosaurus passes out, and at 250 the Utahraptor.
- Awake, it drains 2 per second, starting 5 seconds after the last dose. Knocked out, he sleeps for 10 minutes if nothing keeps him under.
- From 70% he runs from whoever drugs him, unless they are close enough to bite. He also runs when something he cannot reach keeps shooting him (`FleeGoal`).
- The signs: from half way he staggers, hangs his head and slows down. Asleep, he breathes faster, twitches and blinks when he is about to wake up.
- `/dinomod torpor set <targets> <amount>` changes it, and `/dinomod torpor log <true|false>` switches the chat messages.
- Narcotic: rotten flesh + poppy. Tranquilizer arrow: arrow + narcotic.

## Taming

- Right-click a knocked out dinosaur to open its inventory. It eats one item every 30 seconds, best food first.
- The Tyrannosaurus needs 30 meals, about 15 minutes, and the Utahraptor 10, about 5 minutes. Beef, porkchop and mutton are whole meals, other raw or cooked meat is half of one. The lists are the item tags `dinomod:<species>_favorites` and `dinomod:<species>_foods`.
- Both only sleep for 10 minutes, so the Tyrannosaurus needs narcotics: use the button in his inventory, or right-click him with one. Each adds 90 torpor, one more minute for him and more for smaller animals.
- Hurting him sets the taming back, and waking up undoes it. He goes to the player who last fed him or opened his inventory.
- Once tame, right-click switches between staying and following, and sneaking + right-click opens his inventory. With a saddle on, right-click gets on him instead. He fights for his owner and eats from his inventory to heal. He never teleports to his owner: looking after him is part of the game.
- `/dinomod tame <targets>` tames dinosaurs right away.

## Riding

- Craft the Tyrannosaurus saddle from 5 leather, 2 iron ingots, wool and string, and the Utahraptor saddle from 3 leather, 1 iron ingot, wool and string. Put it on with a right-click, or in the saddle slot of his inventory. Only his owner can ride him.
- Right-click to get on, sneak to get off. With a saddle on, the button in his inventory switches between staying and following.
- The movement keys walk him to where you look, and sprint makes him run. He turns in curves (`RiderControl`), and only while walking, so you can look around and shoot while he stands.
- Getting on switches to third person, and getting off back to first. The camera key still works.
- Attack bites where you look, hold it to keep biting. It hits everything in a box in front of him, which is much bigger than his jaws. Without a rider only the jaws hurt. R roars, which can be changed in the controls. The inventory key opens his inventory.
- On a Utahraptor the jump key jumps, about 2.5 blocks high and without losing speed. Hold it to keep jumping. The Tyrannosaurus cannot jump.
- On a Utahraptor G pounces at the place you look at, once every 6 seconds, which can be changed in the controls. What it hits is held down like in a hunt.
- Ridden at a run the Tyrannosaurus breaks trees, at a walk he does not. The Utahraptor never does. While following he only does it after being stuck for 3 seconds (`FollowGoal`).
- He throws his rider off when he passes out.
- The species' `Mount` says where the rider sits, how fast he walks and runs, where a rider's bite hits, where he gets off, and how far away the third person camera is.
- The saddle is its own model, `geo/entity/<species>_saddle.geo.json` with the texture `textures/entity/<species>_saddle.png`. Its bones move with the dinosaur's bones of the same name, so those need the same pivot, rotation and parent.

## Hunting

- The Tyrannosaurus attacks players he sees within 20 blocks of his centre, or 16 if they sneak, and anything that hits him. He gives up beyond 64 blocks, or 10 seconds after losing sight. For the Utahraptor it is 24, 19 and 48 blocks.
- `HuntGoal` charges in a straight line at where the target is heading and bites on the run. Targets that stand still get the lunging bites.
- The Utahraptor jumps onto ledges up to 2 blocks high, and over fences and walls, when they are in his way (`Footing`, `DinosaurMoveControl`).
- He stays out of water more than 1 block deep, and goes around or waits at the shore. If he ends up in it, `LeaveWaterGoal` takes him to the nearest shore. He climbs banks up to 2 blocks high.
- While hunting or fleeing the Tyrannosaurus breaks trees in his way (`TreeBreaker`). Only grown trees count, not placed leaves or log buildings, and the `mobGriefing` game rule turns it off.

## Pouncing and packs

- The Utahraptor crouches for 0.4 seconds, then leaps 4 to 10 blocks, up to 3 blocks higher, to where its target will be (`Pouncing`). Step aside at the right moment or raise a shield, and it misses. It needs 6 seconds before the next leap.
- What it hits takes 4 damage. Players and mobs up to 1.4 blocks wide and 2.2 high are pinned for up to 3 seconds and get three bites of 2 damage. From bigger ones it just drops down.
- A pinned player lies on the ground and cannot walk or jump, but can look, hit, shoot, eat and use items. 8 damage make the raptor let go sooner. Being pinned is the effect `dinomod:pinned`, so it always ends by itself. After that, `dinomod:wary` keeps everyone from pinning the same victim for at least 10 seconds.
- Wild raptors within 32 blocks join a hunt, and so do tame ones with the same owner. They take turns (`PackHunt`): one attacks, or two in a pack of four or more, while the others circle about 7 blocks away from all sides. During a pin the rest keep off. Wild ones also pause between attacks.
- When calm, wild raptors stay within about 10 blocks of each other (`StayTogetherGoal`).
- A wild raptor that is alone and below a quarter of its health runs away.
- For another pack hunter, set `social` in its species and use `PackHuntGoal`, `JoinPackGoal` and `StayTogetherGoal`.
