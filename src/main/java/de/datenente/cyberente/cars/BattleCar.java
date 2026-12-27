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

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A car for two players that hurts mobs.
 *
 * <p>Like a boat, the client of the driver moves the car and sends the position to the server. The server only checks
 * what the car hits.
 */
public class BattleCar extends VehicleEntity {

    private static final byte EVENT_STRIKE = 70;
    private static final int SEATS = 2;
    private static final float STEP_HEIGHT = 1.0625F;
    private static final double GRAVITY = 0.08;
    private static final double VERTICAL_DRAG = 0.98;
    private static final float MAX_HEAD_TURN = 105.0F;
    // A vehicle breaks at 4 damage. Mobs and explosions have to work harder for this one.
    private static final float ARMOR = 0.25F;
    private static final double[] EXIT_ANGLES = {-90.0, 90.0, 180.0, 0.0};
    private static final int[] EXIT_HEIGHTS = {0, 1, -1};
    private static final double EXIT_DISTANCE = 1.7;
    private static final int INTERPOLATION_STEPS = 3;

    private final CarRam ram = new CarRam(this);
    private final WheelAnimation wheels = new WheelAnimation();
    private double speed;
    private float turn;
    private int strikeTicks;
    private @Nullable Vec3 lastPosition;

    public BattleCar(EntityType<? extends BattleCar> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
    }

    // region Driving

    @Override
    public void tick() {
        this.tickDamage();
        super.tick();
        this.getInterpolation().interpolate();
        this.turn = 0.0F;
        if (this.isLocalInstanceAuthoritative()) {
            this.drive();
        } else {
            this.setDeltaMovement(Vec3.ZERO);
        }
        this.applyEffectsFromBlocks();
        if (this.level() instanceof ServerLevel serverLevel) {
            this.tickRam(serverLevel);
        } else {
            this.tickAnimations();
        }
    }

    private void drive() {
        LivingEntity driver = this.getControllingPassenger();
        float throttle = driver == null ? 0.0F : driver.zza;
        float steering = driver == null ? 0.0F : driver.xxa;
        this.speed = CarPhysics.nextSpeed(this.speed, throttle, this.isInWater());
        this.turn = CarPhysics.turn(this.speed, steering);
        this.setYRot(this.getYRot() + this.turn);

        double fall = (this.getDeltaMovement().y - GRAVITY) * VERTICAL_DRAG;
        this.setDeltaMovement(this.getForward().scale(this.speed).add(0.0, fall, 0.0));
        this.move(MoverType.SELF, this.getDeltaMovement());
        if (this.horizontalCollision) {
            this.speed = 0.0;
        }
    }

    /** The driving direction, always horizontal. */
    @Override
    public Vec3 getForward() {
        return Vec3.directionFromRotation(0.0F, this.getYRot());
    }

    @Override
    public float maxUpStep() {
        return STEP_HEIGHT;
    }

    @Override
    protected InterpolationHandler createInterpolationHandler() {
        return LinearInterpolationHandler.create(this, INTERPOLATION_STEPS);
    }

    // endregion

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

    // region Damage

    private void tickDamage() {
        if (this.getHurtTime() > 0) {
            this.setHurtTime(this.getHurtTime() - 1);
        }
        if (this.getDamage() > 0.0F) {
            this.setDamage(this.getDamage() - 1.0F);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        Entity attacker = source.getEntity();
        if (attacker != null && this.hasPassenger(attacker)) {
            return false;
        }
        return super.hurtServer(level, source, attacker instanceof Player ? damage : damage * ARMOR);
    }

    @Override
    protected Item getDropItem() {
        return CarContent.BATTLE_CAR_ITEM;
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(this.getDropItem());
    }

    // endregion

    // region Passengers

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        InteractionResult result = super.interact(player, hand, location);
        if (result != InteractionResult.PASS || player.isSecondaryUseActive()) {
            return result;
        }
        return this.level().isClientSide() || player.startRiding(this)
                ? InteractionResult.SUCCESS
                : InteractionResult.PASS;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return passenger instanceof Player && this.getPassengers().size() < SEATS;
    }

    @Override
    public @Nullable LivingEntity getControllingPassenger() {
        return this.getFirstPassenger() instanceof Player player ? player : null;
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction moveFunction) {
        super.positionRider(passenger, moveFunction);
        passenger.setYRot(passenger.getYRot() + this.turn);
        passenger.setYHeadRot(passenger.getYHeadRot() + this.turn);
        this.limitHeadTurn(passenger);
    }

    @Override
    public void onPassengerTurned(Entity passenger) {
        this.limitHeadTurn(passenger);
    }

    private void limitHeadTurn(Entity passenger) {
        passenger.setYBodyRot(this.getYRot());
        float angle = Mth.wrapDegrees(passenger.getYRot() - this.getYRot());
        float correction = Math.clamp(angle, -MAX_HEAD_TURN, MAX_HEAD_TURN) - angle;
        passenger.yRotO += correction;
        passenger.setYRot(passenger.getYRot() + correction);
        passenger.setYHeadRot(passenger.getYRot());
    }

    /** Next to the car, on the left if there is space. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        for (double angle : EXIT_ANGLES) {
            Vec3 side = Vec3.directionFromRotation(0.0F, (float) (this.getYRot() + angle))
                    .scale(EXIT_DISTANCE);
            for (int height : EXIT_HEIGHTS) {
                BlockPos pos = BlockPos.containing(this.position().add(side)).above(height);
                Vec3 exit = DismountHelper.findSafeDismountLocation(passenger.getType(), this.level(), pos, true);
                if (exit != null) {
                    return exit;
                }
            }
        }
        return super.getDismountLocationForPassenger(passenger);
    }

    // endregion

    // region Behavior as an object in the world

    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.EVENTS;
    }

    @Override
    public boolean isPickable() {
        return !this.isRemoved();
    }

    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
        return true;
    }

    // endregion

    /** Nothing to save: position and direction are saved by Minecraft. */
    @Override
    protected void readAdditionalSaveData(ValueInput input) {}

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {}
}
