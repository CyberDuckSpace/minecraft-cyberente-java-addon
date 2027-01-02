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
package de.datenente.cyberente.client;

import de.datenente.cyberente.cars.CarContent;
import de.datenente.cyberente.cars.CarModel;
import de.datenente.cyberente.client.cars.BattleCarRenderer;
import de.datenente.cyberente.client.cars.ColoredCarRenderer;
import de.datenente.cyberente.client.info.VersionPayload;
import de.datenente.cyberente.client.menus.ServerMenus;
import de.datenente.cyberente.client.modes.ModeFrame;
import de.datenente.cyberente.client.seats.SmoothSeats;
import de.datenente.cyberente.client.servercars.ServerCars;
import de.datenente.cyberente.client.serveritems.ServerItems;
import de.datenente.cyberente.client.serverships.ServerShips;
import de.datenente.cyberente.client.settings.SettingsFile;
import de.datenente.cyberente.client.updates.Updates;
import de.datenente.cyberente.info.ModOnServer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderers;

/** Client part of the mod: how the content looks. */
public class CyberEnteClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        EntityRenderers.register(CarContent.BATTLE_CAR, BattleCarRenderer::new);
        for (CarModel model : CarModel.values()) {
            EntityRenderers.register(CarContent.entityOf(model), ColoredCarRenderer::new);
        }
        CarContent.showItemsIf(() ->
                Minecraft.getInstance().hasSingleplayerServer() || ClientPlayNetworking.canSend(ModOnServer.TYPE));
        // First: the wheels and the fire look at the places it gives the vehicles
        new SmoothSeats(entity -> ServerCars.isCar(entity) || ServerShips.isShip(entity)).register();
        ServerCars.register();
        ServerShips.register();
        ServerItems.register();
        ServerMenus.register();
        ModeFrame.register(SettingsFile.ofGame().load().modeFrame());
        VersionPayload.register();
        Updates.start();
    }
}
