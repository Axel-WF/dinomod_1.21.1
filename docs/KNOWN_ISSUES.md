# Known issues

## 1. Bodies pass through walls

**Status:** open. Affects every dinosaur.

**What happens:** the movement box (the white one in F3+B) is 2.5 x 10 blocks for the Tyrannosaurus, 1 x 2.1 for the Utahraptor and 1.6 x 2.5 for the Pteranodon, and as big as the Tyrannosaurus' for the Spinosaurus, whose sail is 2 blocks higher, just wide enough to reach the middle of each foot. That keeps dinosaurs from floating at ledges, but the body, head and tail reach past it and clip through walls and hills. Trees are only cleared while he hunts, flees, runs with a rider or is stuck, so a calm dinosaur still clips through leaves. Only the Brachiosaurus walks small trees down all the time. Smaller ones like the Utahraptor never clear them: they find their way between trunks, but head and tail brush through. In the air the Pteranodon's wings pass through trees and walls next to it. The Megalodon's box is 3.4 x 5.9 blocks and he is 25 long, so his head and tail go into cliffs and beaches.

**What we want:** dinosaurs only fit where their whole body fits.

**How:** `Footing` and `DinosaurNodeEvaluator` check the space for the white box. They should also check the space the coloured parts (`DinosaurEntity.parts()`) need. Making the white box bigger again brings back floating.

## 2. Targets right under the chest cannot be bitten

**Status:** open. Affects every dinosaur.

**What happens:** bites land about 5 to 13 blocks from the centre of the Tyrannosaurus, and 7 to 16 from that of the Spinosaurus. When a target stands closer than 7 blocks, 9 for the Spinosaurus or 6 for the Triceratops, he backs up first, so someone who stays between his legs is hard to hit. For the Utahraptor and the Pteranodon it is 2 to 4 blocks, but the Utahraptor can also circle away and come back. The Megalodon swims on and turns around instead.

Two giants do not stop each other, so they end up with their heads next to each other's bodies. The jaws of the Tyrannosaurus then come down behind a Mammoth, which is shorter than he is: in tests he lost without hitting it once. A Deinosuchus and a Spinosaurus overlap as well when they fight, and the front of a Deinosuchus sinks into the bank when it lies right at it.

**What we want:** a stomp or tail attack for targets that are too close. The Parasaurolophus has both: `DinosaurAction.STOMP` and `Attacks.Whip`. The Ankylosaurus hits in front and behind, but steps aside first when somebody stands closer than 3 blocks to his middle.

The Brachiosaurus has no such gap: his stomp hits what stands between the neck and the tail.

## 3. Deep water is safe from most dinosaurs

**Status:** by design. Only the Spinosaurus and the Deinosuchus follow a player into a lake, and dive after them, and the Megalodon lives in the sea. The others only wade by choice: about 1 block deep at most, the Brachiosaurus 4.

## 4. A sleeping dinosaur ignores the shape of the ground

**Status:** open. Affects every dinosaur.

**What happens:** he always lies flat, so on a slope or next to a wall parts of him sink into blocks or hang in the air. He also stays put if water flows over him, and can drown. Only the Spinosaurus, the Deinosuchus and the Megalodon float and never drown. Knocked out on land, the Megalodon's fin and tail stick about 2.4 blocks into the ground, because he lies on his back.

## 5. The Ankylosaurus does not mine yet

**Status:** planned with the owner. He likes the auto pick up and the lantern best.

- With a rider his club breaks stone and ore in a small area, with the spin or the tail whip.
- What he breaks goes straight into his inventory.
- The lantern on his saddle really gives light. Now it is only painted.
- The baskets on the saddle always look full, also when his inventory is empty. `saddleLoad()` can hide what is in them, like for the Compsognathus.

## 6. The herd gets lost in rivers and forests

**Status:** open, found by the owner while riding with Triceratops. For later: larger and flatter biomes come first, and then this.

- **Rivers:** they stop at the bank, because most of them only wade, see issue 3. They only turn up after about 10 seconds, once their owner stands on land.
- **Forests:** they get stuck between the trees, turn up near their owner, and get stuck again. A calm one only breaks trees after being stuck for 3 seconds (`FollowGoal`), while the one that is ridden runs right through them.

**What we want:** they swim after their owner, at least across a river, and keep up in a forest.

**How:** probably let whoever follows into deep water (`Footing`, `DinosaurNodeEvaluator`, `LeaveWaterGoal`), because floating and climbing out over a bank already work. In a forest, let big ones that fell behind break trees right away, like with a sprinting rider (`TreeBreaker.isActive`).

## 7. A ridden raptor hangs on a step for half a second

**Status:** open, small. Seen by the owner once after a jump, and it went on by itself.

**What happens:** the server does not accept the way up that the rider's game took and puts the raptor back for up to a second. The log then says `moved wrongly!`. That happened 3 times in 20 minutes of riding.

**Not known yet:** why. Probably the two sides disagree about whether he stands on the ground right after a jump, and only then he steps up. To find out, let a client jump against steps of different heights and compare both sides.

## 8. The firelight on the Brachiosaurus always glows

**Status:** open, small.

**What happens:** the light painted on the deck of its saddle next to the furnace also glows while the furnace is cold.

**How:** it belongs to the bone `torso` of the saddle model. With a bone of its own it can join `station_furnace` in `saddleEmbers()`.
