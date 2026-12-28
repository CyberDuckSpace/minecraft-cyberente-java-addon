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
package de.datenente.cyberente.client.serveritems;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * The items of the CyberEnte server, each as compressed NBT the way Paper writes an item. In front of each its length, in
 * front of all their number.
 */
record ServerItemsPayload(List<byte[]> items) implements CustomPacketPayload {

    /** The server sends the items to everybody who listens here and may use {@code /item}. */
    static final Type<ServerItemsPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("cyberente", "items"));

    static final StreamCodec<FriendlyByteBuf, ServerItemsPayload> CODEC =
            CustomPacketPayload.codec(ServerItemsPayload::write, ServerItemsPayload::read);

    private static ServerItemsPayload read(FriendlyByteBuf buffer) {
        int count = buffer.readInt();
        List<byte[]> items = new ArrayList<>();
        for (int index = 0; index < count; index++) {
            byte[] item = new byte[checkedLength(buffer)];
            buffer.readBytes(item);
            items.add(item);
        }
        // Later versions of the server may add something
        buffer.skipBytes(buffer.readableBytes());
        return new ServerItemsPayload(items);
    }

    /** The length comes from outside: not more than there is. */
    private static int checkedLength(FriendlyByteBuf buffer) {
        int length = buffer.readInt();
        if (length < 0 || length > buffer.readableBytes()) {
            throw new IllegalArgumentException("item of " + length + " bytes, " + buffer.readableBytes() + " left");
        }
        return length;
    }

    private void write(FriendlyByteBuf buffer) {
        buffer.writeInt(this.items.size());
        for (byte[] item : this.items) {
            buffer.writeInt(item.length);
            buffer.writeBytes(item);
        }
    }

    @Override
    public Type<ServerItemsPayload> type() {
        return TYPE;
    }
}
