# Known issues

## 1. Bodies pass through walls

**Status:** open. Affects every dinosaur.

**What happens:** the movement box (the white one in F3+B) is 2.5 x 10 blocks, just wide enough to reach the middle of each foot. That keeps dinosaurs from floating at ledges, but the body, head and tail reach past it and clip through walls and hills. Trees are only cleared while he is hunting, so a calm dinosaur still clips through leaves.

**What we want:** dinosaurs only fit where their whole body fits.

**How:** `Footing` and `DinosaurNodeEvaluator` check the space for the white box. They should also check the space the coloured parts (`DinosaurEntity.parts()`) need. Making the white box bigger again brings back floating.

## 2. Targets right under the chest cannot be bitten

**Status:** open. Affects the Tyrannosaurus.

**What happens:** bites land about 5 to 13 blocks from his centre. When a target stands closer than 7 blocks he backs up first, so someone who stays between his legs is hard to hit.

**What we want:** a stomp or tail attack for targets that are too close.

## 3. Deep water is a safe place

**Status:** by design for now. Dinosaurs do not enter water more than 1 block deep by choice, so a player in a lake cannot be caught.

## 4. A sleeping dinosaur ignores the shape of the ground

**Status:** open. Affects the Tyrannosaurus.

**What happens:** he always lies flat, so on a slope or next to a wall parts of him sink into blocks or hang in the air. He also stays put if water flows over him, and can drown.

## 5. Tame dinosaurs get stuck in forests

**Status:** open. Affects every dinosaur.

**What happens:** dinosaurs only break trees while hunting or fleeing. A tame one that follows its owner has to walk around every tree, and stops when there is no way.
