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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CarNamesTest {

    @ParameterizedTest
    @ValueSource(
            strings = {
                "cyberente:car_red",
                "cyberente:car_light_blue",
                "cyberente:car_battle_red",
                "cyberente:car_new_red"
            })
    void knowsCars(String model) {
        assertTrue(CarNames.isCar(Identifier.parse(model)));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "minecraft:paper",
                "minecraft:car_red",
                "cyberente:ufo",
                "cyberente:card",
                "cyberente_addon:battle_car"
            })
    void ignoresEverythingElse(String model) {
        assertFalse(CarNames.isCar(Identifier.parse(model)));
    }

    @Test
    void channelIsTheOneTheServerLooksFor() {
        assertEquals("cyberente:cars", CarNames.CHANNEL.toString());
    }
}
