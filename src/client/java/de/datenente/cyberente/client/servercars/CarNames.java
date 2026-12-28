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

import net.minecraft.resources.Identifier;

/** The names the CyberEnte server and its resource pack use for cars. */
final class CarNames {

    static final String NAMESPACE = "cyberente";
    /** A client that registers this channel gets the car models, even without the resource pack. */
    static final Identifier CHANNEL = Identifier.fromNamespaceAndPath(NAMESPACE, "cars");

    private static final String MODEL_PREFIX = "car_";
    private static final String TEXTURE_PREFIX = "item/car/";
    private static final String TIRE = "tire";

    private CarNames() {}

    /** Whether an item model is a car: {@code cyberente:car_red}, {@code cyberente:car_van_red}, … */
    static boolean isCar(Identifier itemModel) {
        return itemModel.getNamespace().equals(NAMESPACE) && itemModel.getPath().startsWith(MODEL_PREFIX);
    }

    static boolean isTire(Identifier texture) {
        return isPart(texture, TIRE);
    }

    static CarDetails.Role roleOf(Identifier texture) {
        if (isPart(texture, "headlight")) return CarDetails.Role.HEADLIGHT;
        if (isPart(texture, "taillight")) return CarDetails.Role.TAILLIGHT;
        return isPart(texture, "black") ? CarDetails.Role.BLACK : CarDetails.Role.OTHER;
    }

    private static boolean isPart(Identifier texture, String part) {
        return texture.getNamespace().equals(NAMESPACE) && texture.getPath().equals(TEXTURE_PREFIX + part);
    }
}
