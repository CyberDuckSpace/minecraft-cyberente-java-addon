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

import com.mojang.serialization.JsonOps;
import de.datenente.cyberente.CyberEnte;
import de.datenente.cyberente.client.menus.MenuReader.Message;
import de.datenente.cyberente.client.modes.ModeFrame;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The menus of the CyberEnte server in a window of our own ({@link MenuScreen}). Listening to its channel tells the
 * server that this client can show them; on other servers nothing happens.
 */
public final class ServerMenus {

    private static final Logger LOGGER = LoggerFactory.getLogger(CyberEnte.MOD_ID);

    /** Came while the game was loading a world, which has a screen of its own. */
    private static @Nullable ServerMenu waiting;

    private ServerMenus() {}

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(MenuPayload.TYPE, MenuPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(MenuAnswerPayload.TYPE, MenuAnswerPayload.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(
                MenuPayload.TYPE, (payload, context) -> receive(payload.json(), context.client()));
        ClientTickEvents.END_CLIENT_TICK.register(ServerMenus::showWaiting);
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> waiting = null);
    }

    static void receive(String json, Minecraft client) {
        if (client.level == null || client.player == null) return;
        Message message;
        try {
            message = Message.of(json);
        } catch (RuntimeException broken) {
            LOGGER.warn("A menu of the server cannot be read", broken);
            return;
        }
        switch (message.type()) {
            case Message.OPEN -> open(message, client);
            case Message.CLOSE -> close(message.menu(), client);
            case Message.MODE -> ModeFrame.show(message.color());
            default -> LOGGER.debug("Unknown message about menus: {}", message.type());
        }
    }

    private static void open(Message message, Minecraft client) {
        ServerMenu menu;
        try {
            menu = new MenuReader(client.level.registryAccess().createSerializationContext(JsonOps.INSTANCE))
                    .menu(message);
        } catch (RuntimeException broken) {
            LOGGER.warn("A menu of the server cannot be shown", broken);
            send(MenuAnswer.failed(message.menu()));
            return;
        }
        waiting = menu;
        showWaiting(client);
    }

    private static void showWaiting(Minecraft client) {
        ServerMenu menu = waiting;
        if (menu == null || client.player == null || client.gui.screen() instanceof LevelLoadingScreen) return;
        waiting = null;
        if (client.player.isDeadOrDying()) {
            send(MenuAnswer.closed(menu.number()));
            return;
        }
        if (client.gui.screen() instanceof MenuScreen screen) {
            // The same window, so nothing flickers and the mouse stays
            screen.show(menu);
            return;
        }
        // The server would think the chest is still open
        if (client.gui.screen() instanceof AbstractContainerScreen<?>) client.player.closeContainer();
        client.gui.setScreen(new MenuScreen(menu, ServerMenus::send));
    }

    private static void close(int number, Minecraft client) {
        if (waiting != null && waiting.number() == number) waiting = null;
        if (client.gui.screen() instanceof MenuScreen screen && screen.menu().number() == number)
            screen.closeByServer();
    }

    /** Whether the server has the plugin of this mod. */
    public static boolean isOnCyberEnte() {
        return ClientPlayNetworking.canSend(MenuAnswerPayload.TYPE);
    }

    private static void send(String answer) {
        // Not any more while the player leaves
        if (isOnCyberEnte()) {
            ClientPlayNetworking.send(new MenuAnswerPayload(answer));
        }
    }
}
