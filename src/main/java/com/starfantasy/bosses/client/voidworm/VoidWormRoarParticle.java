package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.bosses.entity.voidworm.VoidWormTuning;
import com.starfantasy.bosses.entity.voidworm.VoidWormAssault;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class VoidWormRoarParticle extends TextureSheetParticle {
    private final float startSize, endSize;
    private final Quaternionf orientation;
    private VoidWormRoarParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        this(level,x,y,z,sprites,VoidWormTuning.ROAR_WAVE_START_SIZE,VoidWormTuning.ROAR_WAVE_END_SIZE,VoidWormTuning.ROAR_WAVE_TICKS,null);
    }
    private VoidWormRoarParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites,
                                 float startSize, float endSize, int ticks, Quaternionf orientation) {
        super(level, x, y, z);
        this.startSize = startSize; this.endSize = endSize; this.orientation = orientation;
        xd = yd = zd = 0;
        hasPhysics = false;
        lifetime = ticks;
        alpha = 0.65F;
        pickSprite(sprites);
        setSize(endSize * 2, endSize * 2);
    }
    @Override public float getQuadSize(float partial) {
        return Mth.lerp(Mth.clamp((age + partial) / lifetime, 0, 1),startSize,endSize);
    }
    @Override public void render(VertexConsumer buffer, Camera camera, float partial) {
        alpha = 0.65F * Mth.clamp((lifetime - age - partial) / 10, 0, 1);
        if (orientation == null) { super.render(buffer, camera, partial); return; }
        var eye = camera.getPosition();
        float px = (float)(Mth.lerp(partial,xo,x)-eye.x), py = (float)(Mth.lerp(partial,yo,y)-eye.y), pz = (float)(Mth.lerp(partial,zo,z)-eye.z);
        float size = getQuadSize(partial);
        Vector3f[] corners = {new Vector3f(-1,-1,0),new Vector3f(-1,1,0),new Vector3f(1,1,0),new Vector3f(1,-1,0)};
        float[] u = {getU1(),getU1(),getU0(),getU0()}, v = {getV1(),getV0(),getV0(),getV1()};
        for (var corner : corners) corner.rotate(orientation).mul(size).add(px,py,pz);
        for (int side=0;side<2;side++) for (int j=0;j<4;j++) {
            int i=side==0?j:3-j;var p=corners[i];
            buffer.vertex(p.x,p.y,p.z).uv(u[i],v[i]).color(rCol,gCol,bCol,alpha).uv2(getLightColor(partial)).endVertex();
        }
    }
    @Override protected int getLightColor(float partial) { return 0xF000F0; }
    @Override public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }
    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            Vector3f forward=new Vector3f((float)dx,(float)dy,(float)dz);
            if(forward.lengthSquared()<1e-8)return new VoidWormRoarParticle(level, x, y, z, sprites);
            Quaternionf rotation=new Quaternionf().rotationTo(new Vector3f(0,0,1),forward.normalize());
            return new VoidWormRoarParticle(level,x,y,z,sprites,VoidWormTuning.ROAR_WAVE_START_SIZE,VoidWormTuning.ROAR_WAVE_END_SIZE,VoidWormTuning.ROAR_WAVE_TICKS,rotation);
        }
    }
    public record TrailProvider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            Vector3f forward = new Vector3f((float)dx,(float)dy,(float)dz);
            if (forward.lengthSquared() < 1e-8) forward.set(0,0,1);
            Quaternionf rotation = new Quaternionf().rotationTo(new Vector3f(0,0,1),forward.normalize());
            return new VoidWormRoarParticle(level,x,y,z,sprites,VoidWormAssault.TRAIL_START_SIZE,
                    VoidWormAssault.TRAIL_END_SIZE,VoidWormAssault.TRAIL_TICKS,rotation);
        }
    }
}
