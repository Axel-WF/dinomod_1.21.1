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

## Animations

Animate in the same Blockbench project, then export with **Animation > Export Animations** to `common/src/main/resources/assets/dinomod/animations/entity/<species>.animation.json`.

- Needed: `animation.<species>.idle`, `walk`, `run`, `roar`, `bite`, `bite_low` and `bite_run`.
- Only rotation and position keyframes with plain numbers work, linear or smooth. No scale, no Molang.
- Walk and run stay in place, and both start as the right foot lands. The species' `walkStride` and `runStride` say how many blocks one cycle covers; the game speeds the cycle up or down to match how fast the dinosaur really moves, and mixes from walk to run as he gets faster.
- In attacks, moving the `root` bone forward moves the dinosaur itself. The bites use this to lunge.
- Bites hurt whatever the head touches during the ticks listed in `DinosaurAction`.
- `bite_run` plays on top of the run, so leave out the `root`, `body` and leg bones.
- F3+T reloads animations for looks. Hitboxes and lunges need a restart.

Watch one in-game with `/dinomod animate @e[type=dinomod:tyrannosaurus,limit=1,sort=nearest] roar` (or `bite`, `bite_low`, `bite_run`).

## Hunting

- He attacks players he sees within 20 blocks of his centre, or 16 if they sneak, and anything that hits him. He gives up beyond 64 blocks, or 10 seconds after losing sight.
- `HuntGoal` charges in a straight line at where the target is heading and bites on the run. Targets that stand still get the lunging bites.
- He stays out of water more than 1 block deep, and goes around or waits at the shore. If he ends up in it, `LeaveWaterGoal` takes him to the nearest shore.
- While hunting he breaks trees in his way (`TreeBreaker`). Only grown trees count, not placed leaves or log buildings, and the `mobGriefing` game rule turns it off.
