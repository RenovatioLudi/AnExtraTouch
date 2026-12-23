package gtnhqol.anextratouch.client;

import net.minecraft.client.Camera;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.level.ParticleGroupRenderState;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;

/** Draws the waves. The game's own group skips a particle whose centre is off screen; a wave is up to 7 wide. */
public final class WaveGroup extends ParticleGroup<Particles.WaveParticle> {

    private final QuadParticleRenderState state = new QuadParticleRenderState();

    public WaveGroup(ParticleEngine engine) {
        super(engine);
    }

    @Override
    public ParticleGroupRenderState extractRenderState(Frustum frustum, Camera camera, float partial) {
        for (Particles.WaveParticle wave : particles) {
            wave.extract(state, camera, partial);
        }
        return state;
    }
}
