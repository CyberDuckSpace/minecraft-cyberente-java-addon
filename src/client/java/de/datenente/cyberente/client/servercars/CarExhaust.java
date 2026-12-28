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
package de.datenente.cyberente.client.servercars;

import de.datenente.cyberente.client.displays.Displays;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** The clouds from the exhaust pipes: a few while the engine runs, many while the car gets faster. */
final class CarExhaust {

    static final int IDLE_INTERVAL = 14;
    static final int DRIVING_INTERVAL = 6;
    static final int ACCELERATING_INTERVAL = 2;

    private static final double STANDING = 0.02;
    /** The server speeds a car up with 0.015 blocks per tick². */
    private static final double ACCELERATING = 0.006;

    /** Blocks per tick that a cloud moves away from the car, and up. */
    private static final double SPEED = 0.03;

    private static final double RISE = 0.01;

    private CarExhaust() {}

    /** Ticks between two clouds of a car with a driver. */
    static int interval(double way, double acceleration) {
        if (acceleration > ACCELERATING) return ACCELERATING_INTERVAL;
        return Math.abs(way) < STANDING ? IDLE_INTERVAL : DRIVING_INTERVAL;
    }

    /** @param pipes in blocks from the middle of the model, +Z is where the car looks */
    static void tick(Entity car, List<Vector3fc> pipes, float yaw, double way, double acceleration) {
        int interval = interval(way, acceleration);
        if (pipes.isEmpty() || car.tickCount % interval != 0) return;
        double radians = Math.toRadians(yaw);
        double backX = Math.sin(radians) * SPEED;
        double backZ = -Math.cos(radians) * SPEED;
        for (Vector3fc pipe : pipes) {
            Vector3f place = placeOf(car, pipe);
            car.level()
                    .addParticle(
                            ParticleTypes.WHITE_SMOKE,
                            car.getX() + place.x,
                            car.getY() + place.y,
                            car.getZ() + place.z,
                            backX,
                            RISE,
                            backZ);
        }
    }

    /** From the model to the world, relative to the entity. */
    private static Vector3f placeOf(Entity car, Vector3fc pipe) {
        Vector3f place = new Vector3f(pipe);
        if (car instanceof Display display) {
            Displays.rotationOf(display).transform(place);
            place.add(display.renderState().transformation().get(1.0F).translation());
        } else {
            place.y += ServerCars.MODEL_LIFT;
        }
        return place.rotateY((float) Math.toRadians(-car.getYRot()));
    }
}
