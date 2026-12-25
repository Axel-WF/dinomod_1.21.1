package net.axelwf.dinomod.client;

import dev.architectury.event.events.client.ClientTickEvent;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * The lanterns on saddles really shine: this game puts one of vanilla's invisible light blocks into the air next to them, and moves it along.
 * The server knows nothing about that, so none of them can stay behind in the world. It also means that monsters do not care.
 */
public final class SaddleLight {
    /** Ticks between two looks, and how far it may be away from its lantern until it moves, in blocks. */
    private static final int INTERVAL = 4;
    private static final double SLACK = 1.6;
    /** How high the lanterns hang, compared to the height of the animal. */
    private static final double HEIGHT = 1.2;
    /** From this much daylight on nobody sees it. */
    private static final float BRIGHT = 9.0F;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private static final Map<DinosaurEntity, Lamp> LAMPS = new HashMap<>();
    private static @Nullable ClientLevel world;

    private SaddleLight() {
    }

    static void register() {
        ClientTickEvent.CLIENT_POST.register(minecraft -> {
            if (minecraft.level != world) {
                // With the old world everything in it is gone as well.
                LAMPS.clear();
                world = minecraft.level;
            }
            if (world != null && !minecraft.isPaused() && world.getGameTime() % INTERVAL == 0) {
                update(world);
            }
        });
    }

    private static void update(ClientLevel level) {
        for (Iterator<Map.Entry<DinosaurEntity, Lamp>> lamps = LAMPS.entrySet().iterator(); lamps.hasNext();) {
            Map.Entry<DinosaurEntity, Lamp> lamp = lamps.next();
            if (!shines(level, lamp.getKey())) {
                lamp.getValue().takeAway(level);
                lamps.remove();
            }
        }
        for (DinosaurEntity dinosaur : ((DinosaurTracker) level).dinomod$dinosaurs()) {
            if (shines(level, dinosaur)) {
                carry(level, dinosaur);
            }
        }
    }

    private static boolean shines(ClientLevel level, DinosaurEntity dinosaur) {
        return dinosaur.saddleLight() > 0 && dinosaur.isSaddled() && !dinosaur.isRemoved() && dinosaur.isAlive() && !dinosaur.isInvisible()
            && level.getBrightness(LightLayer.SKY, lantern(dinosaur)) * level.getSkyDarken(1.0F) < BRIGHT;
    }

    private static BlockPos lantern(DinosaurEntity dinosaur) {
        return BlockPos.containing(dinosaur.getX(), dinosaur.getY() + dinosaur.getBbHeight() * HEIGHT, dinosaur.getZ());
    }

    private static void carry(ClientLevel level, DinosaurEntity dinosaur) {
        Lamp old = LAMPS.get(dinosaur);
        BlockPos place = lantern(dinosaur);
        if (old != null && old.isThere(level) && old.pos.closerThan(place, SLACK)) {
            return;
        }
        BlockPos free = level.getBlockState(place).isAir() ? place : level.getBlockState(place.below()).isAir() ? place.below() : null;
        if (free != null) {
            BlockState light = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, dinosaur.saddleLight());
            Lamp lamp = new Lamp(free, level.getBlockState(free), light);
            // The new one first, or it would flicker.
            if (level.setBlock(free, light, FLAGS)) {
                LAMPS.put(dinosaur, lamp);
                if (old != null) {
                    old.takeAway(level);
                }
            }
        }
    }

    /** @param before what was there, one of the kinds of air */
    private record Lamp(BlockPos pos, BlockState before, BlockState light) {
        /** Not any more if the server has said that there is something else, or the chunk has gone. That always counts. */
        private boolean isThere(ClientLevel level) {
            return level.getBlockState(pos) == light;
        }

        private void takeAway(ClientLevel level) {
            if (isThere(level)) {
                level.setBlock(pos, before, FLAGS);
            }
        }
    }
}
