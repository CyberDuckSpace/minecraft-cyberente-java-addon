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
package de.datenente.cyberente.client.lights;

import de.datenente.cyberente.cars.CarContent;
import net.minecraft.resources.Identifier;

/** The white pictures that lights are made of ({@code scripts/light_textures.py}). */
public enum LightShape {
    /** The lit glass of a lamp. */
    LAMP("lamp"),
    /** A round shine. */
    GLOW("glow"),
    /** Fire, wide at the nozzle. */
    FLAME("flame"),
    /** Light that gets wider and weaker. */
    BEAM("beam");

    private final Identifier texture;

    LightShape(String name) {
        this.texture = CarContent.id("item/light/" + name);
    }

    Identifier texture() {
        return this.texture;
    }
}
