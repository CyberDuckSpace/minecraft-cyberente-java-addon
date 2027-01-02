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

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.DynamicOps;
import de.datenente.cyberente.client.menus.ServerMenu.Entry;
import de.datenente.cyberente.client.menus.ServerMenu.Icon;
import de.datenente.cyberente.client.menus.ServerMenu.Input;
import de.datenente.cyberente.client.menus.ServerMenu.Kind;
import de.datenente.cyberente.client.menus.ServerMenu.Option;
import de.datenente.cyberente.client.menus.ServerMenu.Search;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import org.jspecify.annotations.Nullable;

/**
 * Reads the messages of the server. Fields it does not know are ignored, so the server may add some. Everything here
 * throws a {@link RuntimeException} for a message that is not right.
 */
final class MenuReader {

    /** More than a server ever shows at once. */
    private static final int MAX_LIST = 200;

    private final DynamicOps<JsonElement> ops;

    /** @param ops JSON with the registries of the server */
    MenuReader(DynamicOps<JsonElement> ops) {
        this.ops = ops;
    }

    /** What every message has. */
    record Message(String type, int menu, JsonObject json) {

        static final String OPEN = "open";
        static final String CLOSE = "close";

        /** About no menu: the player is in a special mode, or not any more. */
        static final String MODE = "mode";

        static Message of(String text) {
            JsonObject json = JsonParser.parseString(text).getAsJsonObject();
            return new Message(json.get("type").getAsString(), json.get("menu").getAsInt(), json);
        }

        /** Of a mode, like {@code #FFD740}; null if he is in none, or if it is no colour. */
        @Nullable Integer color() {
            String color = this.json.has("color") ? this.json.get("color").getAsString() : "";
            return color.matches("#[0-9a-fA-F]{6}") ? Integer.decode(color) : null;
        }
    }

    ServerMenu menu(Message message) {
        JsonObject json = message.json();
        Kind kind = Kind.valueOf(json.get("kind").getAsString().toUpperCase(Locale.ROOT));
        List<Entry> buttons = list(json, "buttons", this::entry);
        Entry exit = optional(json, "exit", this::entry);
        if (kind == Kind.QUESTION ? buttons.isEmpty() : exit == null) {
            throw new IllegalArgumentException("A menu without a way out");
        }
        return new ServerMenu(
                message.menu(),
                kind,
                text(json.get("title")),
                list(json, "texts", this::text),
                list(json, "inputs", this::input),
                list(json, "tabs", this::entry),
                buttons,
                json.get("columns").getAsInt(),
                json.get("page").getAsInt(),
                json.get("pages").getAsInt(),
                optional(json, "previous", this::entry),
                optional(json, "next", this::entry),
                exit,
                optional(json, "search", this::search));
    }

    // region Parts
    private static <T> List<T> list(JsonObject json, String name, Function<JsonElement, T> read) {
        JsonArray array = json.getAsJsonArray(name);
        if (array.size() > MAX_LIST) throw new IllegalArgumentException(array.size() + " " + name);
        List<T> list = new ArrayList<>();
        array.forEach(element -> list.add(read.apply(element)));
        return List.copyOf(list);
    }

    private static <T> @Nullable T optional(JsonObject json, String name, Function<JsonElement, T> read) {
        return json.has(name) ? read.apply(json.get(name)) : null;
    }

    private static boolean is(JsonObject json, String name) {
        return json.has(name) && json.get(name).getAsBoolean();
    }

    private Component text(JsonElement json) {
        return ComponentSerialization.CODEC.parse(this.ops, json).getOrThrow();
    }

    private Entry entry(JsonElement element) {
        JsonObject json = element.getAsJsonObject();
        return new Entry(
                json.get("button").getAsInt(),
                text(json.get("label")),
                optional(json, "hint", this::text),
                optional(json, "icon", MenuReader::icon),
                is(json, "chosen"),
                is(json, "locked"),
                is(json, "closes"));
    }

    private static Icon icon(JsonElement element) {
        JsonObject json = element.getAsJsonObject();
        return new Icon(
                json.get("item").getAsString(),
                optional(json, "data", data -> Base64.getDecoder().decode(data.getAsString())));
    }

    private Search search(JsonElement element) {
        if (input(element.getAsJsonObject().get("input")) instanceof Input.Text field) {
            return new Search(entry(element), field);
        }
        throw new IllegalArgumentException("A search without a text");
    }

    private Input input(JsonElement element) {
        JsonObject json = element.getAsJsonObject();
        String key = json.get("key").getAsString();
        Component label = text(json.get("label"));
        JsonElement initial = json.get("initial");
        return switch (json.get("type").getAsString()) {
            case "text" ->
                new Input.Text(
                        key, label, initial.getAsString(), json.get("max").getAsInt());
            case "choice" -> {
                List<Option> options = list(json, "options", this::option);
                if (options.isEmpty()) throw new IllegalArgumentException("Nothing to choose");
                yield new Input.Choice(key, label, initial.getAsString(), options);
            }
            case "range" ->
                new Input.Range(
                        key,
                        label,
                        initial.getAsFloat(),
                        json.get("min").getAsFloat(),
                        json.get("max").getAsFloat(),
                        json.get("step").getAsFloat());
            case String other -> throw new IllegalArgumentException("Unknown input " + other);
        };
    }

    private Option option(JsonElement element) {
        JsonObject json = element.getAsJsonObject();
        return new Option(json.get("id").getAsString(), text(json.get("label")));
    }
    // endregion
}
