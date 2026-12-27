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

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A car for two players that hurts mobs. The server checks what it hits. */
public class BattleCar extends Car {

    private static final byte EVENT_STRIKE = 70;
    private static final int SEATS = 2;

    private final CarRam ram = new CarRam(this);
    private final WheelAnimation wheels = new WheelAnimation();
    private int strikeTicks;
    private @Nullable Vec3 lastPosition;

    public BattleCar(EntityType<? extends BattleCar> type, Level level) {
        super(type, level, SEATS, CarPhysics.MAX_SPEED);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level() instanceof ServerLevel serverLevel) {
            this.tickRam(serverLevel);
        } else {
            this.tickAnimations();
        }
    }

    // region Ram

    private void tickRam(ServerLevel level) {
        Vec3 movement = this.lastPosition == null ? Vec3.ZERO : this.position().subtract(this.lastPosition);
        this.lastPosition = this.position();
        this.ram.tick(level);
        if (!(this.getControllingPassenger() instanceof ServerPlayer driver)) {
            return;
        }
        this.ram.hitWhileDriving(level, movement);
        if (driver.getLastClientInput().jump() && this.ram.strike(level)) {
            level.broadcastEntityEvent(this, EVENT_STRIKE);
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_STRIKE) {
            this.strikeTicks = StrikeAnimation.LENGTH_TICKS;
        } else {
            super.handleEntityEvent(id);
        }
    }

    // endregion

    // region Animations (client only)

    private void tickAnimations() {
        if (this.strikeTicks > 0) {
            this.strikeTicks--;
        }
        double distance = this.position().subtract(this.xo, this.yo, this.zo).dot(this.getForward());
        this.wheels.tick(distance, this.steering(distance));
    }

    /** Only the client of the driver knows the keys, the others see how the car turns. */
    private float steering(double distance) {
        LivingEntity driver = this.getControllingPassenger();
        if (driver != null && this.isLocalInstanceAuthoritative()) {
            return Math.signum(driver.xxa);
        }
        return WheelAnimation.steeringOf(distance, Mth.wrapDegrees(this.getYRot() - this.yRotO));
    }

    /** Ticks since the mouth began to strike, for {@link StrikeAnimation}. */
    public float getStrikeTime(float partialTicks) {
        return StrikeAnimation.LENGTH_TICKS - Math.max(this.strikeTicks - partialTicks, 0.0F);
    }

    public WheelAnimation getWheels() {
        return this.wheels;
    }

    // endregion

    @Override
    protected Item getDropItem() {
        return CarContent.BATTLE_CAR_ITEM;
    }

    /** Nothing to save: position and direction are saved by Minecraft. */
    @Override
    protected void readAdditionalSaveData(ValueInput input) {}

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {}
}
