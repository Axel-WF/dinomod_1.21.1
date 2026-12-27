# Known issues

## 1. Bodies pass through walls

**Status:** mostly solved. Affects every dinosaur.

**What happens:** the movement box (the white one in F3+B) is much smaller than the body, only as wide as the feet stand. That keeps dinosaurs from floating at ledges, but chest, neck, head and tail reach past it. `Elbowroom` keeps them out of walls: neck and tail bend away, a stroll ends before the head is in a wall, whoever stands does not turn into one, and a rider has to stop as well.

**What is left:** twelve species that stroll in pens for 7 minutes have their head in a wall for 5 % of the time, their body for 2 % and their tail for 7 % (17, 19 and 28 % before). It happens in corners, when they walk past an edge or turn around with their back to a wall, and when they hunt. Their chest can still get into trunks and steep hills, on purpose: otherwise the big ones would hardly get anywhere in a forest. In the air and in the water nothing bends, so the wings of a Pteranodon still pass through things. They cannot hurt anybody through a wall, see `Cover`.

**How to go on:** `Footing` and `DinosaurNodeEvaluator` only plan with the white box. They could keep more distance from walls when there is enough room. A bigger white box brings back floating. `HitTest_elbowroom.java` measures it.

## 2. Targets right under the chest cannot be bitten

**Status:** solved for the Tyrannosaurus, the Spinosaurus and the Allosaurus, open for everybody else. Those three have `bite_near` for whoever stands 2 to 6 blocks from their middle, and the Tyrannosaurus also has his tail spin. Only between their legs, closer than about 2 blocks, they still have to back up, the Tyrannosaurus just until he can spin again.

**What happens:** when a target stands closer than 6 blocks to a Triceratops, he backs up first, so someone who stays between his legs is hard to hit. For the Utahraptor and the Pteranodon it is 2 to 4 blocks, but the Utahraptor can also circle away and come back. The Megalodon swims on and turns around instead.

Two giants do not stop each other, so they end up with their heads next to each other's bodies. The jaws of the Tyrannosaurus then come down behind a Mammoth, which is shorter than he is: in tests he lost without hitting it once. A Deinosuchus and a Spinosaurus overlap as well when they fight, and the front of a Deinosuchus sinks into the bank when it lies right at it.

**What we want:** the same for the others: a `bite_near`, or a stomp or tail attack. The Parasaurolophus has both: `DinosaurAction.STOMP` and `Attacks.Whip`. The Ankylosaurus hits in front and behind, but steps aside first when somebody stands closer than 3 blocks to his middle.

The Brachiosaurus has no such gap: his stomp hits what stands between the neck and the tail.

A gap of the same kind is left at the Spinosaurus: whoever runs around him about 7 blocks from his middle is too close for his running bite and too far for `bite_near`. He keeps starting the running bite and misses every time, 0 of 117 in `HitTest_crowd.java`. `HuntGoal.snapWouldLand` takes the target for somebody who runs straight on, and does not measure the animation. Asking `Striking.willHit` there did not help him, and kept the Allosaurus from biting at that distance at all.

## 3. Deep water is safe from most dinosaurs

**Status:** by design. Only the Spinosaurus and the Deinosuchus follow a player into a lake, and dive after them, and the Megalodon, the Mosasaurus, the Ichthyosaurus, the Elasmosaurus, the Archelon and the Dunkleosteus live in the sea. The others only wade by choice: about 1 block deep at most, the Brachiosaurus 4. Tame ones do when they follow their owner or go home (`DinosaurNavigation.setMaySwim`), but not to fight, so a herd does not attack anything on the other side of a river.

## 4. A sleeping dinosaur ignores the shape of the ground

**Status:** open. Affects every dinosaur.

**What happens:** he always lies flat, so on a slope or next to a wall parts of him sink into blocks or hang in the air. He also stays put if water flows over him, and can drown. Only the Spinosaurus, the Deinosuchus, the Megalodon, the Mosasaurus, the Ichthyosaurus, the Elasmosaurus and the Dunkleosteus float and never drown. Knocked out on land, the Megalodon's fin and tail stick about 2.4 blocks into the ground, because he lies on his back, and the fin of the Dunkleosteus half a block.

## 5. The Ankylosaurus does not mine yet

**Status:** planned with the owner. He likes the auto pick up and the lantern best.

- With a rider his club breaks stone and ore in a small area, with the spin or the tail whip.
- What he breaks goes straight into his inventory.
- The lantern on his saddle really gives light. Now it is only painted.
- The Doedicurus has both already: a `Mine` for the blocks and the swings, and `saddleLight()`, see [CODE_GUIDE.md](CODE_GUIDE.md#shared-systems-who-uses-what).
- The baskets on the saddle always look full, also when his inventory is empty. `saddleLoad()` can hide what is in them, like for the Compsognathus.

## 6. A ridden raptor hangs on a step for half a second

**Status:** open, small. Seen by the owner once after a jump, and it went on by itself.

**What happens:** the server does not accept the way up that the rider's game took and puts the raptor back for up to a second. The log then says `moved wrongly!`. That happened 3 times in 20 minutes of riding.

**One cause is fixed:** a raptor could not jump out of water it can stand in, so it hung at every bank higher than one block (`DinosaurEntity.isJumpingOut`).

**Not known yet:** whether that was all. Probably the two sides disagree about whether he stands on the ground right after a jump, and only then he steps up. To find out, let a client jump against steps of different heights and compare both sides.

## 7. The firelight on the Brachiosaurus always glows

**Status:** open, small.

**What happens:** the light painted on the deck of its saddle next to the furnace also glows while the furnace is cold.

**How:** it belongs to the bone `torso` of the saddle model. With a bone of its own it can join `station_furnace` in `saddleEmbers()`.

## 8. Monsters appear in the light of a Doedicurus

**Status:** by design for now.

**What happens:** the lantern on his pack is only light for the eyes. The server knows nothing of it, so monsters appear around him as in the dark.

**Why:** real light would need blocks in the world, and those stay behind when the game stops at the wrong moment.

## 9. Old worlds keep their distant sea

**Status:** by design. Worlds of the type DinoMod from before 26.12.2026 have larger continents. In the worst one of 20 it is 5600 blocks from the spawn to the sea.

**Why:** a world with other continents in its new land would get walls where that meets the old land. Only new worlds have [near seas](WORLD.md#the-seas).

**What helps:** `/locate biome #minecraft:is_ocean` finds any sea. `minecraft:ocean` is only one of ten kinds.

## 10. `/locate biome` freezes the game when it finds nothing

**Status:** open. Vanilla does it as well, for about 15 seconds. In our land it takes about 40.

**What happens:** Minecraft looks at 965,000 places within 6400 blocks, and the server waits. Our rivers make each place about 2.5 times as much work as in vanilla.

**What helps:** ask for a tag like `#minecraft:is_ocean`, or go closer first. The nearer the biome, the faster it is.

**How:** the search asks at 6 heights, and the rivers are calculated again for each of them. Remembering them for a column would save most of it.
