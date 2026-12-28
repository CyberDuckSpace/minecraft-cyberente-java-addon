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
package de.datenente.cyberente.client.serverships;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.resources.Identifier;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** The spaceships this mod knows, from {@code ships.json} ({@code scripts/copy_ship_assets.py}). */
record ShipKinds(List<ShipKind> all) {

    static final String NAMESPACE = "cyberente";
    /** The underside of the UFO, an item model of its own. */
    static final String RING = "ufo_ring";

    private static final String FILE = "/assets/cyberente_addon/ships.json";
    private static final int HEX = 16;

    /** The ships in the jar. */
    static ShipKinds bundled() {
        try (InputStream file = ShipKinds.class.getResourceAsStream(FILE)) {
            if (file == null) throw new IllegalStateException(FILE + " is missing");
            return read(new InputStreamReader(file, StandardCharsets.UTF_8));
        } catch (IOException problem) {
            throw new UncheckedIOException(problem);
        }
    }

    static ShipKinds read(Reader json) {
        return new ShipKinds(list(JsonParser.parseReader(json).getAsJsonArray(), ShipKinds::kind));
    }

    /** The ship whose hull this item model is. */
    Optional<ShipKind> ofModel(Identifier model) {
        if (!model.getNamespace().equals(NAMESPACE)) return Optional.empty();
        return this.all.stream().filter(kind -> kind.isLook(model.getPath())).findFirst();
    }

    static boolean isRing(Identifier model) {
        return model.getNamespace().equals(NAMESPACE) && model.getPath().equals(RING);
    }

    /** The ship with the underside {@link #RING}. */
    Optional<ShipKind> withRing() {
        return this.all.stream().filter(kind -> !kind.ringLamps().isEmpty()).findFirst();
    }

    private static ShipKind kind(JsonElement element) {
        JsonObject ship = element.getAsJsonObject();
        JsonElement flame = ship.get("flame");
        return new ShipKind(
                ship.get("id").getAsString(),
                ship.get("speed").getAsDouble(),
                list(ship.getAsJsonArray("engines"), ShipKinds::place),
                ship.get("nozzle").getAsFloat(),
                flame.isJsonNull() ? 0 : Integer.parseInt(flame.getAsString().substring(1), HEX),
                list(ship.getAsJsonArray("lamps"), ShipKinds::place),
                list(ship.getAsJsonArray("ringLamps"), ShipKinds::place),
                list(ship.getAsJsonArray("shapes"), ShipKinds::shape));
    }

    private static ShipKind.Shape shape(JsonElement element) {
        JsonObject shape = element.getAsJsonObject();
        List<ShipKind.Box> hull = list(shape.getAsJsonArray("hull"), ShipKinds::box);
        List<ShipKind.Box> all = new ArrayList<>(hull);
        all.addAll(list(shape.getAsJsonArray("ring"), ShipKinds::box));
        return new ShipKind.Shape(List.copyOf(all), hull.size());
    }

    private static ShipKind.Box box(JsonElement element) {
        JsonObject box = element.getAsJsonObject();
        Vector3fc size = place(box.get("size"));
        return new ShipKind.Box(box.get("block").getAsString(), size.x(), size.y(), size.z());
    }

    private static Vector3fc place(JsonElement element) {
        JsonArray place = element.getAsJsonArray();
        return new Vector3f(
                place.get(0).getAsFloat(),
                place.get(1).getAsFloat(),
                place.get(2).getAsFloat());
    }

    private static <T> List<T> list(JsonArray array, Function<JsonElement, T> reader) {
        List<T> values = new ArrayList<>();
        array.forEach(element -> values.add(reader.apply(element)));
        return List.copyOf(values);
    }
}
