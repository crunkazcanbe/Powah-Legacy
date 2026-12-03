package com.pride.powah.item;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;

/** Charged Snowball: lightning wherever it lands. */
public class EntityChargedSnowball extends EntityThrowable {
    public EntityChargedSnowball(World w) { super(w); }
    public EntityChargedSnowball(World w, EntityLivingBase thrower) { super(w, thrower); }

    @Override
    protected void onImpact(RayTraceResult r) {
        if (r.entityHit != null) r.entityHit.attackEntityFrom(DamageSource.causeThrownDamage(this, getThrower()), r.entityHit instanceof EntityBlaze ? 3 : 0);
        if (!world.isRemote) {
            world.addWeatherEffect(new EntityLightningBolt(world, Math.floor(posX) + 0.5, Math.floor(posY), Math.floor(posZ) + 0.5, false));
            world.setEntityState(this, (byte) 3);
            setDead();
        }
    }
}
