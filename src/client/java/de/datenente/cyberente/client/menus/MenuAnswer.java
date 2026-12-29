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
package de.datenente.cyberente.client.menus;

import com.google.gson.JsonObject;
import java.util.Map;

/** What the mod tells the server about a menu. It only names a button, what that does is up to the server. */
final class MenuAnswer {

    private MenuAnswer() {}

    /** @param values texts and numbers by the key of their input */
    static String click(int menu, int button, Map<String, Object> values) {
        JsonObject json = message("click", menu);
        json.addProperty("button", button);
        JsonObject filled = new JsonObject();
        values.forEach((key, value) -> {
            if (value instanceof Number number) filled.addProperty(key, number);
            else filled.addProperty(key, value.toString());
        });
        json.add("values", filled);
        return json.toString();
    }

    static String closed(int menu) {
        return message("closed", menu).toString();
    }

    /** The server shows it as a menu of Minecraft then. */
    static String failed(int menu) {
        return message("failed", menu).toString();
    }

    private static JsonObject message(String type, int menu) {
        JsonObject json = new JsonObject();
        json.addProperty("type", type);
        json.addProperty("menu", menu);
        return json;
    }
}
