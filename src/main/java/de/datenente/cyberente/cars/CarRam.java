/*
 * MIT License
 *
 * Copyright (c) 2025 - 2026 KeksGauner, CyberEnte
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package de.datenente.cyberente.cars;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The weapon of the car (server only): hits mobs while driving and bites when the mouth shoots forward. */
class CarRam {

    private static final int COOLDOWN_TICKS = 20;
    private static final double WIDTH = 2.2;
    private static final double HEIGHT = 1.8;
    private static final double BUMPER_DISTANCE = 1.4;
    private static final double STRIKE_REACH = 2.0;
    private static final double IMPACT_KNOCKBACK = 1.0;
    private static final double STRIKE_KNOCKBACK = 1.5;
    private static final double MOUTH_DISTANCE = 2.9;
    private static final double MOUTH_HEIGHT = 0.5;
    private static final int SPARKS = 15;

    private final BattleCar car;
    private int cooldown;
    private int ticksToBite;

    CarRam(BattleCar car) {
        this.car = car;
    }

    void tick(ServerLevel level) {
        if (this.cooldown > 0) {
            this.cooldown--;
        }
        if (this.ticksToBite > 0 && --this.ticksToBite == 0) {
            this.bite(level);
        }
    }

    /** @param movement how far the car moved in this tick */
    void hitWhileDriving(ServerLevel level, Vec3 movement) {
        float damage = RamDamage.ofImpact(movement.dot(this.car.getForward()));
        if (damage > 0.0F) {
            // The way back to the last position, or fast cars jump over mobs.
            AABB area = this.bumper().expandTowards(movement.reverse());
            this.hit(level, area, damage, IMPACT_KNOCKBACK);
        }
    }

    /**
     * Opens the mouth, the bite follows when it is out.
     *
     * @return false while the mouth is still moving back
     */
    boolean strike(ServerLevel level) {
        if (this.cooldown > 0) {
            return false;
        }
        this.cooldown = COOLDOWN_TICKS;
        this.ticksToBite = StrikeAnimation.BITE_TICK;
        this.playSound(level, SoundEvents.PISTON_EXTEND);
        return true;
    }

    private void bite(ServerLevel level) {
        this.playSound(level, SoundEvents.EVOKER_FANGS_ATTACK);
        this.showSparks(level, ParticleTypes.ELECTRIC_SPARK);
        AABB area = this.bumper().expandTowards(this.car.getForward().scale(STRIKE_REACH));
        if (this.hit(level, area, RamDamage.STRIKE, STRIKE_KNOCKBACK)) {
            this.showSparks(level, ParticleTypes.CRIT);
        }
    }

    private void showSparks(ServerLevel level, ParticleOptions particle) {
        Vec3 mouth = this.car
                .position()
                .add(this.car.getForward().scale(MOUTH_DISTANCE))
                .add(0.0, MOUTH_HEIGHT, 0.0);
        level.sendParticles(particle, mouth.x, mouth.y, mouth.z, SPARKS, 0.4, 0.2, 0.4, 0.4);
    }

    private AABB bumper() {
        Vec3 center = this.car
                .position()
                .add(this.car.getForward().scale(BUMPER_DISTANCE))
                .add(0.0, HEIGHT / 2.0, 0.0);
        return AABB.ofSize(center, WIDTH, HEIGHT, WIDTH);
    }

    /** @return whether a mob was hurt */
    private boolean hit(ServerLevel level, AABB area, float damage, double knockback) {
        DamageSource source =
                level.damageSources().source(CarContent.RAM_DAMAGE, this.car, this.car.getControllingPassenger());
        Vec3 forward = this.car.getForward();
        boolean hitSomething = false;
        for (Mob mob : level.getEntitiesOfClass(Mob.class, area, this::isTarget)) {
            if (mob.hurtServer(level, source, damage)) {
                mob.knockback(knockback, -forward.x, -forward.z, source, damage);
                hitSomething = true;
            }
        }
        if (hitSomething) {
            this.playSound(level, SoundEvents.PLAYER_ATTACK_KNOCKBACK);
        }
        return hitSomething;
    }

    /** Pets, villagers and passengers are safe. */
    private boolean isTarget(Mob mob) {
        boolean pet = mob instanceof OwnableEntity ownable && ownable.getOwnerReference() != null;
        return mob.isAlive() && !pet && !(mob instanceof AbstractVillager) && !this.car.hasPassenger((Entity) mob);
    }

    private void playSound(ServerLevel level, SoundEvent sound) {
        level.playSound(null, this.car.blockPosition(), sound, SoundSource.PLAYERS, 1.0F, 0.9F);
    }
}
