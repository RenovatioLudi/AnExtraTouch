package gtnhqol.anextratouch.client;

import gtnhqol.anextratouch.AnExtraTouch;
import gtnhqol.anextratouch.Settings;
import gtnhqol.anextratouch.mixin.ChannelAccessor;
import gtnhqol.anextratouch.mixin.SoundEngineAccessor;
import gtnhqol.anextratouch.mixin.SoundManagerAccessor;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.openal.AL10;

/** The client side's way in: the loaders call these, and so do the mixins. */
public final class ClientHooks {

    // AL_EXT_SOURCE_RADIUS
    private static final int AL_SOURCE_RADIUS = 0x1031;

    public static final String KEY_SETTINGS = "key." + AnExtraTouch.MODID + ".config";

    private static ClientLevel level;
    private static KeyMapping settingsKey;
    private static final List<FadingSound> unspread = new ArrayList<>();

    private ClientHooks() {
    }

    /** {@code key} opens the settings screen; it is unbound until the player binds it. */
    public static void start(KeyMapping key) {
        settingsKey = key;
        AnExtraTouch.deathPoof = ClientHooks::poof;
    }

    /** Once at the end of every client tick. */
    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        while (settingsKey != null && settingsKey.consumeClick()) {
            //#if <=26.1.2
            mc.setScreen(new ConfigScreen(null));
            //#else
            mc.gui.setScreen(new ConfigScreen(null));
            //#endif
        }
        if (mc.level != level) {
            level = mc.level;
            clear();
        }
        LocalPlayer player = mc.player;
        unspread.forEach(ClientHooks::spread);
        unspread.clear();
        if (level == null || player == null) return;
        NeiSounds.tick();
        if (mc.isPaused()) return;
        Vec3 viewer = cameraPosition();
        CameraShake.tick(player);
        WetDrips.tick(level, viewer);
        ThermalFx.tick(level, viewer, mc.options.particles().get().ordinal());
        Waterfalls.tick(level, viewer);
        Waves.tick(level, player);
    }

    /** A block changed, or a chunk came or went. */
    public static void terrainChanged() {
        Waves.forgetShores();
    }

    static Vec3 cameraPosition() {
        //#if <=1.21.1
        return Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        //#elif <=26.1.2
        return Minecraft.getInstance().gameRenderer.getMainCamera().position();
        //#else
        return Minecraft.getInstance().gameRenderer.mainCamera().position();
        //#endif
    }

    private static void clear() {
        WetDrips.clear();
        ThermalFx.clear();
        Waterfalls.clear();
        Waves.clear();
        CameraShake.reset();
        NeiSounds.clear();
    }

    /** The mob's death animation has ended. */
    private static void poof(LivingEntity entity) {
        Settings s = AnExtraTouch.settings();
        if (!s.extraEntityPoof || s.extraSoundsVolume <= 0 || !entity.level().isClientSide()) return;
        float size = (float) Math.sqrt(entity.getBbHeight() * entity.getBbWidth()) * 0.4f;
        float pitch = size + (2 - size) * 0.65f + (float) ((Math.random() - 0.5) / 3);
        Sounds.play(Sounds.at(Sounds.event("entity.poof"), SoundSource.PLAYERS, (float) (0.7 * s.extraSoundsVolume),
                pitch, entity.getX(), entity.getY(), entity.getZ()));
    }

    /** Wraps the screenshot report, so that a saved screenshot clicks like a shutter. */
    public static Consumer<Component> screenshot(Consumer<Component> report) {
        return message -> {
            report.accept(message);
            if (message.getContents() instanceof TranslatableContents text
                    && text.getKey().equals("screenshot.success")) {
                // the report comes from the thread that wrote the file
                Minecraft.getInstance().execute(() -> {
                    Settings s = AnExtraTouch.settings();
                    if (s.extraScreenshots && s.extraSoundsVolume > 0) {
                        Sounds.play(Sounds.flat(Sounds.event("screenshot"), SoundSource.PLAYERS,
                                (float) s.extraSoundsVolume, 1));
                    }
                });
            }
        };
    }

    /** For a sound the game hasn't started yet: spreads it at the next tick. */
    static void spreadSoon(FadingSound sound) {
        unspread.add(sound);
    }

    /** Spreads a playing sound around the listener when nearer than its radius. */
    static void spread(FadingSound sound) {
        var engine = ((SoundManagerAccessor) Minecraft.getInstance().getSoundManager()).anextratouch$engine();
        var handle = ((SoundEngineAccessor) engine).anextratouch$channels().get(sound);
        if (handle == null) return;
        float radius = sound.sourceRadius();
        handle.execute(channel -> {
            if (AL10.alIsExtensionPresent("AL_EXT_SOURCE_RADIUS")) {
                AL10.alSourcef(((ChannelAccessor) channel).anextratouch$source(), AL_SOURCE_RADIUS, radius);
                AL10.alGetError();
            }
        });
    }
}
