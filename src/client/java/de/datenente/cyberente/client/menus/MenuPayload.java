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

import java.nio.charset.StandardCharsets;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * A message about menus from the server, as JSON. The number in the channel is the version of the messages: a server
 * with another one does not find this channel at the player and shows him the menus of Minecraft.
 */
record MenuPayload(String json) implements CustomPacketPayload {

    static final Type<MenuPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("cyberente", "menu/1"));

    static final StreamCodec<FriendlyByteBuf, MenuPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> write(payload.json(), buffer), buffer -> new MenuPayload(read(buffer)));

    /** The whole message is the text, there is no length in front. */
    static String read(FriendlyByteBuf buffer) {
        return buffer.readCharSequence(buffer.readableBytes(), StandardCharsets.UTF_8)
                .toString();
    }

    static void write(String json, FriendlyByteBuf buffer) {
        buffer.writeBytes(json.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public Type<MenuPayload> type() {
        return TYPE;
    }
}
