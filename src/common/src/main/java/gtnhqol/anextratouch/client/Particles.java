package gtnhqol.anextratouch.client;

import gtnhqol.anextratouch.AnExtraTouch;
import gtnhqol.anextratouch.logic.Wave;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
//#if <=1.21.1
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
//#else
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.data.AtlasIds;
//#endif
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
//#if 1.20.1
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
//#elif <=1.21.1
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
//#endif

/** The mod's particles. They go straight to the particle engine, so shader packs treat them as particles. */
public final class Particles {

    // Waves get their own group, so a wide crest isn't dropped just because its middle is off screen.
    //#if >=26.2
    public static final ParticleRenderType WAVES = new ParticleRenderType(AnExtraTouch.MODID + ":waves", "AW");
    //#elif >=26.1.2
    public static final ParticleRenderType WAVES = new ParticleRenderType(AnExtraTouch.MODID + ":waves");
    //#endif

    private Particles() {
    }

    //#if <=1.21.1
    private static TextureAtlasSprite sprite(boolean own, String name) {
        TextureAtlas atlas = (TextureAtlas) Minecraft.getInstance().getTextureManager()
                .getTexture(TextureAtlas.LOCATION_PARTICLES);
        return atlas.getSprite(own ? Ids.mod(name) : Ids.vanilla(name));
    }
    //#else
    private static TextureAtlasSprite sprite(boolean own, String name) {
        return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES)
                .getSprite(own ? Ids.mod(name) : Ids.vanilla(name));
    }
    //#endif

    private static void add(Particle particle) {
        Minecraft.getInstance().particleEngine.add(particle);
    }

    static void drip(ClientLevel level, double x, double y, double z, int colour) {
        add(new Drip(level, x, y, z, colour));
    }

    static void steam(ClientLevel level, double x, double y, double z, boolean solid) {
        add(new Steam(level, x, y, z, solid));
    }

    static void flame(ClientLevel level, double x, double y, double z, double rise, float scale) {
        add(new Flame(level, x, y, z, rise, scale));
    }

    static void lava(ClientLevel level, double x, double y, double z, double rise) {
        Particle drop = Minecraft.getInstance().particleEngine.createParticle(ParticleTypes.LAVA, x, y, z, 0, 0, 0);
        if (drop == null) return;
        drop.setParticleSpeed((level.getRandom().nextDouble() - 0.5) * 0.12, rise, (level.getRandom().nextDouble() - 0.5) * 0.12);
    }

    static Waves.WaveHandle wave(ClientLevel level, Wave wave) {
        WaveParticle particle = new WaveParticle(level, wave);
        add(particle);
        return particle;
    }

    /** A one-quad particle with a sprite of our choosing. */
    private abstract static class Quad extends
            //#if <=1.21.1
            TextureSheetParticle
            //#else
            SingleQuadParticle
            //#endif
    {
        private final boolean translucent;

        Quad(ClientLevel level, double x, double y, double z, TextureAtlasSprite first, boolean translucent) {
            //#if <=1.21.1
            super(level, x, y, z);
            setSprite(first);
            //#else
            super(level, x, y, z, first);
            //#endif
            this.translucent = translucent;
        }

        /** With the little random drift 1.7.10 gives a particle created with a velocity. */
        Quad(ClientLevel level, double x, double y, double z, double dx, double dy, double dz,
                TextureAtlasSprite first) {
            //#if <=1.21.1
            super(level, x, y, z, dx, dy, dz);
            setSprite(first);
            //#else
            super(level, x, y, z, dx, dy, dz, first);
            //#endif
            this.translucent = false;
        }

        //#if <=1.21.1
        @Override
        public ParticleRenderType getRenderType() {
            return translucent ? ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT
                    : ParticleRenderType.PARTICLE_SHEET_OPAQUE;
        }
        //#else
        @Override
        protected SingleQuadParticle.Layer getLayer() {
            return translucent ? SingleQuadParticle.Layer.TRANSLUCENT : SingleQuadParticle.Layer.OPAQUE;
        }
        //#endif

        /** Moves to the next tick; false once the particle has lived its life. */
        boolean advance() {
            xo = x;
            yo = y;
            zo = z;
            if (age++ >= lifetime) {
                remove();
                return false;
            }
            return true;
        }
    }

    /** A drop off a wet creature, tinted with the biome's water colour. */
    private static final class Drip extends Quad {

        Drip(ClientLevel level, double x, double y, double z, int colour) {
            super(level, x, y, z, sprite(false, "drip_fall"), false);
            setColor((colour >> 16 & 255) / 255f, (colour >> 8 & 255) / 255f, (colour & 255) / 255f);
            setSize(0.01f, 0.01f);
            gravity = 0.06f;
            lifetime = (int) (64 / (random.nextFloat() * 0.8 + 0.2));
        }

        @Override
        public void tick() {
            if (!advance()) return;
            yd -= gravity;
            move(xd, yd, zd);
            xd *= 0.98;
            yd *= 0.98;
            zd *= 0.98;
            if (onGround) {
                remove();
                add(new Splash(level, x, y, z, rCol, gCol, bCol));
                return;
            }
            BlockPos pos = BlockPos.containing(x, y, z);
            var fluid = level.getFluidState(pos);
            if (!fluid.isEmpty() && y < pos.getY() + fluid.getHeight(level, pos)) remove();
        }
    }

    /** The little hop when a drop lands. */
    private static final class Splash extends Quad {

        Splash(ClientLevel level, double x, double y, double z, float red, float green, float blue) {
            super(level, x, y, z, 0, 0, 0, sprite(true, "drip_splash_" + (int) (Math.random() * 4)));
            xd *= 0.3;
            yd = random.nextFloat() * 0.2 + 0.1;
            zd *= 0.3;
            setColor(red, green, blue);
            setSize(0.01f, 0.01f);
            gravity = 0.04f;
            lifetime = (int) (8 / (random.nextFloat() * 0.8 + 0.2));
        }

        @Override
        public void tick() {
            if (!advance()) return;
            yd -= gravity;
            move(xd, yd, zd);
            xd *= 0.98;
            yd *= 0.98;
            zd *= 0.98;
            if (onGround) {
                if (random.nextBoolean()) remove();
                xd *= 0.7;
                zd *= 0.7;
            }
        }
    }

    /** A rising puff that ignores players (the game's own cloud particle is dragged to their feet). */
    private static final class Steam extends Quad {

        private final float fullSize;

        Steam(ClientLevel level, double x, double y, double z, boolean solid) {
            super(level, x, y, z, 0, 0, 0, sprite(false, "generic_7"));
            xd *= 0.1;
            yd = solid ? 0.04 : 0.08;
            zd *= 0.1;
            float grey = 1 - random.nextFloat() * 0.3f;
            setColor(grey, grey, grey);
            fullSize = quadSize * 1.875f * (solid ? 0.5f : 1);
            lifetime = (int) (40 / (random.nextDouble() * 0.8 + 0.3));
        }

        @Override
        public float getQuadSize(float partial) {
            return fullSize * Math.min(1, (age + partial) / lifetime * 32);
        }

        @Override
        public void tick() {
            if (!advance()) return;
            setSprite(sprite(false, "generic_" + Math.max(0, 7 - age * 8 / lifetime)));
            move(xd, yd, zd);
            xd *= 0.96;
            yd *= 0.96;
            zd *= 0.96;
            if (onGround) {
                xd *= 0.7;
                zd *= 0.7;
            }
        }
    }

    /** A tongue of flame thrown up from lava; it brightens as it goes. */
    private static final class Flame extends Quad {

        private final float jetSize;

        Flame(ClientLevel level, double x, double y, double z, double rise, float scale) {
            super(level, x, y, z, 0, 0, 0, sprite(false, "flame"));
            xd *= 0.01;
            yd = rise;
            zd *= 0.01;
            jetSize = 0.1f * scale;
            lifetime = (int) (8 / (random.nextDouble() * 0.8 + 0.2)) + 4;
            hasPhysics = false;
        }

        @Override
        public float getQuadSize(float partial) {
            float share = (age + partial) / lifetime;
            return jetSize * (1 - share * share * 0.5f);
        }

        //#if <=1.21.1
        @Override
        public int getLightColor(float partial) {
            return glow(super.getLightColor(partial), partial);
        }
        //#else
        @Override
        protected int getLightCoords(float partial) {
            return glow(super.getLightCoords(partial), partial);
        }
        //#endif

        private int glow(int light, float partial) {
            float share = Math.min(1, (age + partial) / lifetime);
            int block = Math.min(240, (light & 255) + (int) (share * 240));
            return block | (light >> 16 & 255) << 16;
        }
    }

    /** One coastal wave, lying flat on the water. The texture is square with the crest's depth padded out. */
    static final class WaveParticle extends Quad implements Waves.WaveHandle {

        private static final String[] SIZES = { "small", "medium", "large" };

        private final Wave wave;
        private final Quaternionf facing;

        WaveParticle(ClientLevel level, Wave wave) {
            super(level, wave.x, wave.y, wave.z, sprite(true, "wave/" + SIZES[wave.size] + "_0"), true);
            this.wave = wave;
            facing = new Quaternionf().rotationY((float) Mth.atan2(-wave.dirX, -wave.dirZ))
                    .rotateX((float) (-Math.PI / 2));
            quadSize = wave.width / 2;
            setSize(wave.width, 0.1f);
            setPos(wave.x, wave.y, wave.z);
            hasPhysics = false;
            lifetime = Integer.MAX_VALUE;
            setAlpha(0);
        }

        @Override
        public boolean gone() {
            return !isAlive();
        }

        @Override
        public void discard() {
            remove();
        }

        @Override
        public void tick() {
            if (!AnExtraTouch.wavesOn()) {
                remove();
                return;
            }
            boolean near = wave.tick(new LevelTerrain(level));
            xo = wave.prevX;
            yo = wave.prevY;
            zo = wave.prevZ;
            setPos(wave.x, wave.y, wave.z);
            if (wave.dead) {
                remove();
                return;
            }
            age++;
            if (near) Waves.breaking(wave, level);
        }

        private void prepare(float partial) {
            setSprite(sprite(true, "wave/" + SIZES[wave.size] + "_" + wave.frame(partial)));
            setAlpha(wave.alpha(partial));
        }

        /** Lit from the water under the crest, and glowing on full moon nights. */
        private boolean moonlit() {
            if (!AnExtraTouch.settings().waveFullMoonGlow) return false;
            //#if <=1.21.1
            // isDay() keeps its value from joining on the client, so read the clock
            long clock = level.getDayTime() % 24000;
            return !level.dimensionType().hasFixedTime() && clock >= 13000 && clock < 23000
                    && level.getMoonPhase() == 0;
            //#else
            return level.isDarkOutside() && level.environmentAttributes()
                    .getValue(net.minecraft.world.attribute.EnvironmentAttributes.MOON_PHASE, position())
                    == net.minecraft.world.level.MoonPhase.FULL_MOON;
            //#endif
        }

        private BlockPos litFrom() {
            return new BlockPos(wave.lightX, wave.lightY, wave.lightZ);
        }

        //#if <=1.21.1
        @Override
        public int getLightColor(float partial) {
            return moonlit() ? 0xF000F0 : LevelRenderer.getLightColor(level, litFrom());
        }
        //#elif <=26.1.2
        @Override
        protected int getLightCoords(float partial) {
            return moonlit() ? 0xF000F0
                    : net.minecraft.client.renderer.LevelRenderer.getLightCoords(level, litFrom());
        }
        //#else
        @Override
        protected int getLightCoords(float partial) {
            return moonlit() ? 0xF000F0 : net.minecraft.util.LightCoordsUtil.getLightCoords(level, litFrom());
        }
        //#endif

        //#if >=26.1.2
        private net.minecraft.world.phys.Vec3 position() {
            return new net.minecraft.world.phys.Vec3(x, y, z);
        }

        @Override
        public ParticleRenderType getGroup() {
            return WAVES;
        }
        //#endif

        //#if 1.20.1
        @Override
        public void render(VertexConsumer buffer, Camera camera, float partial) {
            prepare(partial);
            Vec3 eye = camera.getPosition();
            float cx = (float) (Mth.lerp(partial, xo, x) - eye.x());
            float cy = (float) (Mth.lerp(partial, yo, y) - eye.y());
            float cz = (float) (Mth.lerp(partial, zo, z) - eye.z());
            int light = getLightColor(partial);
            corner(buffer, 1, -1, cx, cy, cz, getU1(), getV1(), light);
            corner(buffer, 1, 1, cx, cy, cz, getU1(), getV0(), light);
            corner(buffer, -1, 1, cx, cy, cz, getU0(), getV0(), light);
            corner(buffer, -1, -1, cx, cy, cz, getU0(), getV1(), light);
        }

        private void corner(VertexConsumer buffer, float side, float along, float cx, float cy, float cz, float u,
                float v, int light) {
            Vector3f p = new Vector3f(side, along, 0).rotate(facing).mul(quadSize).add(cx, cy, cz);
            buffer.vertex(p.x(), p.y(), p.z()).uv(u, v).color(rCol, gCol, bCol, alpha).uv2(light).endVertex();
        }
        //#elif <=1.21.1
        @Override
        public FacingCameraMode getFacingCameraMode() {
            return (target, camera, partial) -> target.set(facing);
        }

        @Override
        public void render(VertexConsumer buffer, Camera camera, float partial) {
            prepare(partial);
            super.render(buffer, camera, partial);
        }
        //#else
        @Override
        public SingleQuadParticle.FacingCameraMode getFacingCameraMode() {
            return (target, camera, partial) -> target.set(facing);
        }

        @Override
        public void extract(net.minecraft.client.renderer.state.level.QuadParticleRenderState state,
                net.minecraft.client.Camera camera, float partial) {
            prepare(partial);
            super.extract(state, camera, partial);
        }
        //#endif
    }
}
