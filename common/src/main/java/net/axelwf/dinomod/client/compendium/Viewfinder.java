package net.axelwf.dinomod.client.compendium;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.client.ClientPlayerEvent;
import dev.architectury.event.events.client.ClientRawInputEvent;
import dev.architectury.event.events.client.ClientTickEvent;
import dev.architectury.networking.NetworkManager;
import java.util.List;
import java.util.Optional;
import net.axelwf.dinomod.client.compendium.Canvas.Icon;
import net.axelwf.dinomod.client.compendium.Pictures.Key;
import net.axelwf.dinomod.compendium.Moment;
import net.axelwf.dinomod.item.FieldCameraItem;
import net.axelwf.dinomod.network.CameraPayload;
import net.axelwf.dinomod.network.SubjectPayload;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

/** The view through the camera: its frame, its zoom, and the picture it takes. */
public final class Viewfinder {
    /** How many times bigger everything looks. */
    private static final float[] ZOOMS = {1.0F, 1.5F, 2.0F, 3.0F, 4.0F, 6.0F, 8.0F};
    /** How much of the screen the frame takes. */
    private static final float PART = 0.8F;
    private static final int CORNER = 22;
    private static final int CROSS = 5;
    private static final int GAP = 4;
    private static final int LINES = 0xFFF6EEDA;
    private static final int SHADOW = 0xA0141008;
    private static final int OUTSIDE = 0x60080A0C;
    private static final int NEW = 0xFF68BDBD;
    private static final long FLASH = 160L;
    private static final long MESSAGE = 2500L;
    /** Without an answer of the server nothing happens to a picture. */
    private static final long PATIENCE = 5000L;

    private static int zoom;
    private static float sentOpening;
    private static @Nullable EntityType<?> species;
    private static int level;
    private static List<Moment> moments = List.of();

    // The picture he has just taken: first it comes from the screen, then the server says what is in it, or the other way round.
    private static boolean pressed;
    private static long pressedAt;
    private static boolean waiting;
    private static @Nullable NativeImage image;
    private static @Nullable SubjectPayload answer;
    private static @Nullable Component message;
    private static long messageAt;

    private Viewfinder() {
    }

    static void register() {
        ClientTickEvent.CLIENT_PRE.register(Viewfinder::tick);
        ClientRawInputEvent.MOUSE_SCROLLED.register((minecraft, x, y) -> minecraft.screen == null && isActive() && zoom(y) ? EventResult.interruptFalse() : EventResult.pass());
        ClientPlayerEvent.CLIENT_PLAYER_QUIT.register(player -> {
            drop();
            Pictures.close();
        });
        NetworkManager.registerReceiver(NetworkManager.s2c(), SubjectPayload.TYPE, SubjectPayload.CODEC, (payload, context) -> context.queue(() -> {
            Pictures.open(payload.album());
            if (payload.picture()) {
                answer = payload;
                finish();
            } else {
                species = payload.species().orElse(null);
                level = payload.level();
                moments = payload.moments();
            }
        }));
    }

    /** Whether the player looks through it, so that there are no hands and no bars. */
    public static boolean isActive() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player != null && minecraft.options.getCameraType().isFirstPerson() && minecraft.getCameraEntity() == minecraft.player && FieldCameraItem.isLookingThrough(minecraft.player);
    }

    /** With a camera in his hand he takes a picture of an animal, instead of telling it something. Returns whether he does. */
    public static boolean raise(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        if (player == null || player.isHandsBusy() || minecraft.hitResult == null || minecraft.hitResult.getType() != HitResult.Type.ENTITY || !(player.getMainHandItem().getItem() instanceof FieldCameraItem)) {
            return false;
        }
        minecraft.gameMode.useItem(player, player.getUsedItemHand());
        return true;
    }

    private static void tick(Minecraft minecraft) {
        if (minecraft.player == null || !FieldCameraItem.isLookingThrough(minecraft.player)) {
            species = null;
            moments = List.of();
            sentOpening = 0.0F;
            zoom = 0;
        } else if (minecraft.screen == null && isActive()) {
            while (minecraft.options.keyAttack.consumeClick()) {
                press(minecraft);
            }
            float opening = opening(minecraft);
            if (opening != sentOpening) {
                sentOpening = opening;
                NetworkManager.sendToServer(new CameraPayload(opening, false));
            }
        }
        if (waiting && Util.getMillis() - pressedAt > PATIENCE) {
            drop();
        }
    }

    private static boolean zoom(double turned) {
        int next = Mth.clamp(zoom + Mth.sign(turned), 0, ZOOMS.length - 1);
        if (next != zoom) {
            zoom = next;
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.SPYGLASS_USE, 1.6F, 0.4F));
        }
        return true;
    }

    // ---- what one sees

    /** What the normal angle of view is multiplied with. */
    public static float fieldOfView() {
        float normal = Minecraft.getInstance().options.fov().get() * Mth.DEG_TO_RAD;
        return (float) (2.0 * Math.atan(Math.tan(normal / 2.0F) / ZOOMS[zoom])) / normal;
    }

    /** What the mouse is multiplied with. The closer everything looks, the slower one turns. */
    public static double sensitivity() {
        return isActive() ? 1.0 / ZOOMS[zoom] : 1.0;
    }

    /** Half the height of the picture, for each block of distance. */
    private static float opening(Minecraft minecraft) {
        Window window = minecraft.getWindow();
        return (float) Math.tan(minecraft.options.fov().get() * Mth.DEG_TO_RAD / 2.0F) / ZOOMS[zoom] * high(window.getWidth(), window.getHeight()) / window.getHeight();
    }

    /** How high the frame is. It always has the shape of a picture. */
    private static float high(float width, float height) {
        return Math.min(height, width * Pictures.HEIGHT / Pictures.WIDTH) * PART;
    }

    /** Takes the place of everything that is on the screen otherwise. */
    public static void draw(GuiGraphics graphics) {
        Font font = Minecraft.getInstance().font;
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        int high = Math.round(high(width, height));
        int wide = high * Pictures.WIDTH / Pictures.HEIGHT;
        int left = (width - wide) / 2;
        int top = (height - high) / 2;
        int right = left + wide;
        int bottom = top + high;
        graphics.fill(0, 0, width, top, OUTSIDE);
        graphics.fill(0, bottom, width, height, OUTSIDE);
        graphics.fill(0, top, left, bottom, OUTSIDE);
        graphics.fill(right, top, width, bottom, OUTSIDE);
        for (int shadow = 1; shadow >= 0; shadow--) {
            int color = shadow == 1 ? SHADOW : LINES;
            for (int side = 0; side < 2; side++) {
                int x = side == 0 ? left : right - 1;
                int y = side == 0 ? top : bottom - 1;
                line(graphics, left, y, CORNER, 1, shadow, color);
                line(graphics, right - CORNER, y, CORNER, 1, shadow, color);
                line(graphics, x, top, 1, CORNER, shadow, color);
                line(graphics, x, bottom - CORNER, 1, CORNER, shadow, color);
            }
            line(graphics, width / 2 - GAP - CROSS, height / 2, CROSS, 1, shadow, color);
            line(graphics, width / 2 + GAP, height / 2, CROSS, 1, shadow, color);
            line(graphics, width / 2, height / 2 - GAP - CROSS, 1, CROSS, shadow, color);
            line(graphics, width / 2, height / 2 + GAP, 1, CROSS, shadow, color);
        }
        int text = bottom - 17;
        float times = ZOOMS[zoom];
        String zoomed = "x" + (times == (int) times ? Integer.toString((int) times) : Float.toString(times));
        graphics.drawString(font, zoomed, right - 9 - font.width(zoomed), text, LINES);
        if (species != null) {
            Key key = choose(species, moments);
            Component name = level == 0 ? species.getDescription() : Component.translatable("camera.dinomod.subject", species.getDescription(), level);
            graphics.drawString(font, name, left + 9, text, LINES);
            Component moment = name(key);
            Component news = Pictures.has(key) ? Component.empty() : Component.translatable("camera.dinomod.new");
            int taken = 12 + font.width(moment) + (Pictures.has(key) ? 0 : 4 + font.width(news));
            int x = Math.max((width - taken) / 2, left + 15 + font.width(name));
            new Canvas(graphics, font, 1, 0.0, 0.0).icon(Icon.CAMERA, x, text - 1);
            graphics.drawString(font, moment, x + 12, text, LINES);
            graphics.drawString(font, news, x + 16 + font.width(moment), text, NEW);
        }
        long now = Util.getMillis();
        if (message != null && now - messageAt < MESSAGE) {
            graphics.drawCenteredString(font, message, width / 2, top + 9, LINES);
        }
        if (now - pressedAt < FLASH) {
            graphics.fill(left, top, right, bottom, FastColor.ARGB32.color((int) (200 * (FLASH - now + pressedAt) / FLASH), 255, 255, 255));
        }
    }

    private static void line(GuiGraphics graphics, int x, int y, int width, int height, int shift, int color) {
        graphics.fill(x + shift, y + shift, x + shift + width, y + shift + height, color);
    }

    /** What is in the middle of the page: what it does, or only that it looks good. */
    static Component name(Key key) {
        return Component.translatable("compendium.dinomod.moment." + key.moment().map(Moment::getSerializedName).orElse("portrait"));
    }

    /** Which place a picture takes: that of something it does and he has no picture of, or else of the first thing it does. */
    private static Key choose(EntityType<?> species, List<Moment> moments) {
        return moments.stream().map(moment -> new Key(species, Optional.of(moment))).filter(key -> !Pictures.has(key)).findFirst().orElseGet(() -> new Key(species, moments.stream().findFirst()));
    }

    // ---- taking a picture

    private static void press(Minecraft minecraft) {
        if (!waiting) {
            waiting = true;
            pressed = true;
            pressedAt = Util.getMillis();
            message = null;
            NetworkManager.sendToServer(new CameraPayload(opening(minecraft), true));
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.COMPARATOR_CLICK, 1.4F, 0.6F));
        }
    }

    /** Called when the world is on the screen, and nothing else yet. */
    public static void develop() {
        if (!pressed) {
            return;
        }
        pressed = false;
        NativeImage screen = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget());
        long taken = pressedAt;
        Util.ioPool().execute(() -> {
            NativeImage small;
            try (screen) {
                float high = high(screen.getWidth(), screen.getHeight());
                float wide = high * Pictures.WIDTH / Pictures.HEIGHT;
                small = Pictures.shrink(screen, (screen.getWidth() - wide) / 2.0F, (screen.getHeight() - high) / 2.0F, wide, high, Pictures.WIDTH, Pictures.HEIGHT);
            }
            Minecraft.getInstance().execute(() -> {
                if (waiting && pressedAt == taken) {
                    image = small;
                    finish();
                } else {
                    small.close();
                }
            });
        });
    }

    private static void finish() {
        if (image == null || answer == null) {
            return;
        }
        NativeImage taken = image;
        SubjectPayload subject = answer;
        image = null;
        drop();
        if (subject.species().isEmpty()) {
            taken.close();
            say(Component.translatable("camera.dinomod.nobody"));
            return;
        }
        Key key = choose(subject.species().get(), subject.moments());
        if (Pictures.has(key)) {
            Minecraft.getInstance().setScreen(new PictureChoiceScreen(key, taken));
        } else {
            Pictures.keep(key, taken);
            say(Component.translatable("camera.dinomod.kept", key.species().getDescription(), name(key)));
        }
    }

    private static void drop() {
        if (image != null) {
            image.close();
        }
        image = null;
        answer = null;
        waiting = false;
        pressed = false;
    }

    private static void say(Component text) {
        message = text;
        messageAt = Util.getMillis();
    }
}
