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

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.Vec3;

/**
 * The cars that come in {@link #COLORS}. Looks, seats and speeds are those of the CyberEnte server ({@code
 * car-models.json} and {@code vehicle.json} there).
 */
public enum CarModel {
    CLASSIC(1.8F, 43.2, seat(0.35, 0.05), seat(-0.35, 0.05), seat(0.35, -0.6), seat(-0.35, -0.6)),
    SPORTS(1.2F, 72.0, seat(0.35, -0.1), seat(-0.35, -0.1)),
    SEDAN(1.8F, 54.0, seat(0.37, 0.1), seat(-0.37, 0.1), seat(0.37, -0.6), seat(-0.37, -0.6)),
    COMPACT(1.8F, 36.0, seat(0.33, -0.2), seat(-0.33, -0.2)),
    VAN(
            2.0F,
            32.4,
            seat(0.4, 0.6),
            seat(-0.4, 0.6),
            seat(0.4, -0.15),
            seat(-0.4, -0.15),
            seat(0.4, -0.9),
            seat(-0.4, -0.9)),
    ROVER(1.9F, 43.2, seat(0.32, 0.0), seat(-0.32, 0.0));

    /** The colors there are models for, in the order of the creative menu. */
    public static final List<DyeColor> COLORS = List.of(
            DyeColor.RED,
            DyeColor.ORANGE,
            DyeColor.YELLOW,
            DyeColor.GREEN,
            DyeColor.CYAN,
            DyeColor.LIGHT_BLUE,
            DyeColor.BLUE,
            DyeColor.PURPLE,
            DyeColor.PINK,
            DyeColor.WHITE,
            DyeColor.GRAY,
            DyeColor.BLACK);

    public static final DyeColor DEFAULT_COLOR = DyeColor.RED;

    private static final double SEAT_HEIGHT = 0.65;
    private static final double KMH_PER_BLOCK_PER_TICK = 72.0;
    /** The namespace of the models, they are the same as in the resource pack of the server. */
    private static final String MODEL_NAMESPACE = "cyberente";

    private final float height;
    private final double maxSpeed;
    private final List<Vec3> seats;

    CarModel(float height, double maxSpeedKmh, Vec3... seats) {
        this.height = height;
        this.maxSpeed = maxSpeedKmh / KMH_PER_BLOCK_PER_TICK;
        this.seats = List.of(seats);
    }

    /** Seen in driving direction: +X is left, +Z is front. */
    private static Vec3 seat(double x, double z) {
        return new Vec3(x, SEAT_HEIGHT, z);
    }

    /** Name of entity and item. Never change it, or worlds lose their cars. */
    public String id() {
        return this.name().toLowerCase(Locale.ROOT) + "_car";
    }

    /** The item model that shows the car in this color. */
    public Identifier look(DyeColor color) {
        List<String> parts = new ArrayList<>(List.of("car"));
        // The first car had no name
        if (this != CLASSIC) parts.add(this.name().toLowerCase(Locale.ROOT));
        parts.add(color.getName());
        return Identifier.fromNamespaceAndPath(MODEL_NAMESPACE, String.join("_", parts));
    }

    public float height() {
        return this.height;
    }

    /** Blocks per tick. */
    public double maxSpeed() {
        return this.maxSpeed;
    }

    /** The first one is the driver. */
    public List<Vec3> seats() {
        return this.seats;
    }
}
