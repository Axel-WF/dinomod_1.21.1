# Known issues

## 1. Bodies pass through walls

**Status:** open. Affects every dinosaur.

**What happens:** the movement box (the white one in F3+B) is 2.5 x 10 blocks for the Tyrannosaurus 1 x 2.1 for the Utahraptor and 1.6 x 2.5 for the Pteranodon, just wide enough to reach the middle of each foot. That keeps dinosaurs from floating at ledges, but the body, head and tail reach past it and clip through walls and hills. Trees are only cleared while he hunts, flees, runs with a rider or is stuck, so a calm dinosaur still clips through leaves. The Utahraptor never clears them: it finds its way between trunks, but its head and tail brush through. In the air the Pteranodon's wings pass through trees and walls next to it.

**What we want:** dinosaurs only fit where their whole body fits.

**How:** `Footing` and `DinosaurNodeEvaluator` check the space for the white box. They should also check the space the coloured parts (`DinosaurEntity.parts()`) need. Making the white box bigger again brings back floating.

## 2. Targets right under the chest cannot be bitten

**Status:** open. Affects every dinosaur.

**What happens:** bites land about 5 to 13 blocks from the centre of the Tyrannosaurus. When a target stands closer than 7 blocks he backs up first, so someone who stays between his legs is hard to hit. For the Utahraptor and the Pteranodon it is 2 to 4 blocks, but the Utahraptor can also circle away and come back.

**What we want:** a stomp or tail attack for targets that are too close.

## 3. Deep water is a safe place

**Status:** by design for now. Dinosaurs do not enter water more than 1 block deep by choice, so a player in a lake cannot be caught.

## 4. A sleeping dinosaur ignores the shape of the ground

**Status:** open. Affects every dinosaur.

**What happens:** he always lies flat, so on a slope or next to a wall parts of him sink into blocks or hang in the air. He also stays put if water flows over him, and can drown.
