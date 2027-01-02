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
package de.datenente.cyberente.client.info;

import de.datenente.cyberente.CyberEnte;
import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Never sent: the names of these channels tell the server about this client. One is the version of the mod, so the server
 * can say when there is a newer one.
 */
public record VersionPayload(Type<VersionPayload> type) implements CustomPacketPayload {

    private static final String NAMESPACE = "cyberente";

    /** The CyberEnte server looks for it. */
    private static final String PATH = "mod/";

    /** A click on a command in a menu opens the chat with it. To an older mod the server writes it into the chat. */
    private static final String TYPES_COMMANDS = "window_commands/1";

    public static void register() {
        String version = FabricLoader.getInstance()
                .getModContainer(CyberEnte.MOD_ID)
                .orElseThrow()
                .getMetadata()
                .getVersion()
                .getFriendlyString();
        announce(channel(version));
        announce(Identifier.fromNamespaceAndPath(NAMESPACE, TYPES_COMMANDS));
    }

    private static void announce(Identifier channel) {
        Type<VersionPayload> type = new Type<>(channel);
        StreamCodec<FriendlyByteBuf, VersionPayload> codec =
                CustomPacketPayload.codec((payload, buffer) -> {}, buffer -> {
                    buffer.skipBytes(buffer.readableBytes());
                    return new VersionPayload(type);
                });
        PayloadTypeRegistry.clientboundPlay().register(type, codec);
        ClientPlayNetworking.registerGlobalReceiver(type, (payload, context) -> {});
    }

    /** {@code cyberente:mod/1.0.5} */
    static Identifier channel(String version) {
        String path = version.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]", "_");
        return Identifier.fromNamespaceAndPath(NAMESPACE, PATH + path);
    }
}
