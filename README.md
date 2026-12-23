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
- `DinosaurSpecies.load` in the entity class ties the model, hitboxes and animations together.

## Colors

Every dinosaur has up to six color regions. Paint the texture in full color, and add a region map of the same size that says what can change color:

- `textures/entity/<species>_regions.png` uses one plain color per region: 1 red `#FF0000`, 2 green `#00FF00`, 3 blue `#0000FF`, 4 yellow `#FFFF00`, 5 magenta `#FF00FF`, 6 cyan `#00FFFF`. Leave everything else transparent, and it keeps its painted color.
- The game takes the shading from the painted texture. The lightest scales of a region get the color itself, the others darker shades of it.
- The species' `ColorPalette` lists the colors each region has in the wild and how common they are. The first one is the default. `DinosaurColor` has all colors, including some that never appear in the wild.
- For the Tyrannosaurus: 1 upper coat, 2 lower coat, 3 stripes, 4 spikes and brows, 5 eyes, 6 claws and teeth.

Try them with `/dinomod color <targets> random` or `/dinomod color <targets> <region> <color>`.

## Animations

Animate in the same Blockbench project, then export with **Animation > Export Animations** to `common/src/main/resources/assets/dinomod/animations/entity/<species>.animation.json`.

- Needed: `animation.<species>.idle`, `walk`, `run`, `roar`, `bite`, `bite_low`, `bite_run`, `eat`, `fall`, `sleep`, `wake`, `stir` and `groggy`.
- Only rotation and position keyframes with plain numbers work, linear or smooth. No scale, no Molang.
- Walk and run stay in place, and both start as the right foot lands. The species' `walkStride` and `runStride` say how many blocks one cycle covers; the game speeds the cycle up or down to match how fast the dinosaur really moves, and mixes from walk to run as he gets faster.
- In attacks, moving the `root` bone forward moves the dinosaur itself. The bites use this to lunge.
- Bites hurt whatever the head touches during the ticks listed in `DinosaurAction`.
- `bite_run` plays on top of the run, so leave out the `root`, `body` and leg bones.
- `fall` has to end, and `wake` has to start, in the first pose of `sleep`. Those three need a key for every bone that any walking or idle animation moves. Lying hitboxes are sized from that same pose.
- `stir` is added on top of `sleep` when he is about to wake up, and `groggy` on top of standing and walking when he is about to pass out.
- Eyelids (`left_eyelid`, `right_eyelid`) hide inside the head. To close them, move them 0.7 outwards and 4 down.
- `eat` only moves the jaw, because it plays both standing and lying down.
- F3+T reloads animations for looks. Hitboxes and lunges need a restart.

Watch one in-game with `/dinomod animate @e[type=dinomod:tyrannosaurus,limit=1,sort=nearest] roar` (or `bite`, `bite_low`, `bite_run`).

## Knocking out

- Torpor is hidden. Tranquilizer arrows add 30, doubled on the head and halved on the tail, and less when the bow is not fully drawn. At 900 the Tyrannosaurus passes out.
- Awake, it drains 2 per second, starting 5 seconds after the last dose. Knocked out, he sleeps for 10 minutes if nothing keeps him under.
- From 70% he runs from whoever drugs him, unless they are close enough to bite. He also runs when something he cannot reach keeps shooting him (`FleeGoal`).
- The signs: from half way he staggers, hangs his head and slows down. Asleep, he breathes faster, twitches and blinks when he is about to wake up.
- `/dinomod torpor set <targets> <amount>` changes it, and `/dinomod torpor log <true|false>` switches the chat messages.
- Narcotic: rotten flesh + poppy. Tranquilizer arrow: arrow + narcotic.

## Taming

- Right-click a knocked out dinosaur to open its inventory. It eats one item every 30 seconds, best food first.
- The Tyrannosaurus needs 30 meals, about 15 minutes. Beef, porkchop and mutton are whole meals, other raw or cooked meat is half of one. The lists are the item tags `dinomod:<species>_favorites` and `dinomod:<species>_foods`.
- He only sleeps for 10 minutes, so he needs narcotics: use the button in his inventory, or right-click him with one. Each adds 90 torpor, one more minute.
- Hurting him sets the taming back, and waking up undoes it. He goes to the player who last fed him or opened his inventory.
- Once tame, right-click switches between staying and following, and sneaking + right-click opens his inventory. With a saddle on, right-click gets on him instead. He fights for his owner and eats from his inventory to heal. He never teleports to his owner: looking after him is part of the game.
- `/dinomod tame <targets>` tames dinosaurs right away.

## Riding

- Craft the Tyrannosaurus saddle from 5 leather, 2 iron ingots, wool and string. Put it on with a right-click, or in the saddle slot of his inventory. Only his owner can ride him.
- Right-click to get on, sneak to get off. With a saddle on, the button in his inventory switches between staying and following.
- The movement keys walk him to where you look, and sprint makes him run. He turns in curves (`RiderControl`), and only while walking, so you can look around and shoot while he stands.
- Getting on switches to third person, and getting off back to first. The camera key still works.
- Attack bites where you look, hold it to keep biting. It hits everything in a box in front of him, which is much bigger than his jaws. Without a rider only the jaws hurt. R roars, which can be changed in the controls. The inventory key opens his inventory.
- Ridden at a run he breaks trees, at a walk he does not. While following he only does it after being stuck for 3 seconds (`FollowGoal`).
- He throws his rider off when he passes out.
- The species' `Mount` says where the rider sits, how fast he walks and runs, where a rider's bite hits, and how far away the third person camera is.
- The saddle is its own model, `geo/entity/<species>_saddle.geo.json` with the texture `textures/entity/<species>_saddle.png`. Its bones move with the dinosaur's bones of the same name, so those need the same pivot, rotation and parent.

## Hunting

- He attacks players he sees within 20 blocks of his centre, or 16 if they sneak, and anything that hits him. He gives up beyond 64 blocks, or 10 seconds after losing sight.
- `HuntGoal` charges in a straight line at where the target is heading and bites on the run. Targets that stand still get the lunging bites.
- He stays out of water more than 1 block deep, and goes around or waits at the shore. If he ends up in it, `LeaveWaterGoal` takes him to the nearest shore.
- While hunting or fleeing he breaks trees in his way (`TreeBreaker`). Only grown trees count, not placed leaves or log buildings, and the `mobGriefing` game rule turns it off.
