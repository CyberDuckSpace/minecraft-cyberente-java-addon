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
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import de.datenente.cyberente.client.modes.ModeFrame;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.TestInput;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.dialog.DialogScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

/** A server that talks like CyberEnte Core: its menus open in the window, and it hears what the player does. */
@SuppressWarnings("UnstableApiUsage")
public class ServerMenusClientTest implements FabricClientGameTest {

    private static final int USUAL_WIDTH = 854;
    private static final int USUAL_HEIGHT = 480;

    /** Sum of the differences of two colours that are the same for the eye. */
    private static final int SAME_COLOR = 30;

    private final List<JsonObject> answers = new CopyOnWriteArrayList<>();
    private int number = 100;

    @Override
    public void runTest(ClientGameTestContext context) {
        ServerPlayNetworking.registerGlobalReceiver(
                MenuAnswerPayload.TYPE,
                (payload, answer) ->
                        this.answers.add(JsonParser.parseString(payload.json()).getAsJsonObject()));
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getServer().runCommand("time set noon");
            context.waitTicks(20);
            Consumer<String> server = json -> {
                world.getServer()
                        .runOnServer(game -> ServerPlayNetworking.send(
                                game.getPlayerList().getPlayers().getFirst(), new MenuPayload(json)));
                context.waitTicks(5);
            };
            clicksInAList(context, server);
            staysUntilTheNextMenu(context, server);
            staysAwayAfterADialog(context, server, world);
            keepsTheWindowAfterALink(context, server);
            typesACommand(context, server);
            showsTheFrameOfAMode(context, server);
            fillsInAPage(context, server);
            usesTheKeys(context, server);
            fitsEveryScreen(context, server);
            givesUpOnBrokenMenus(context, server);
            context.runOnClient(client -> client.gui.setScreen(null));
            namesAboveTheHeadAreThoseOfTheTabList(context);
        } finally {
            context.getInput().resizeWindow(USUAL_WIDTH, USUAL_HEIGHT);
            context.restoreDefaultGameOptions();
        }
    }

    /** As the renderer hands it on: the own name is never drawn. */
    private static void namesAboveTheHeadAreThoseOfTheTabList(ClientGameTestContext context) {
        context.runOnClient(client -> {
            Component plain = nameTag(client);
            Component rainbow = Component.empty()
                    .append(Component.literal("La").withColor(0xFF5555))
                    .append(Component.literal("ra").withColor(0x5555FF));
            PlayerInfo info = client.getConnection().getPlayerInfo(client.player.getUUID());
            info.setTabListDisplayName(rainbow);
            if (!rainbow.equals(nameTag(client))) throw new AssertionError("not the name of the tab list");
            info.setTabListDisplayName(null);
            if (!plain.equals(nameTag(client))) throw new AssertionError("not the usual name again");
        });
    }

    private static Component nameTag(Minecraft client) {
        try {
            Method method = EntityRenderer.class.getDeclaredMethod("getNameTag", Entity.class);
            method.setAccessible(true);
            return (Component)
                    method.invoke(client.getEntityRenderDispatcher().getRenderer(client.player), client.player);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }

    // region Menus
    /** The example both projects have, with another number so every one is new. */
    private JsonObject example(String name) {
        try (var file = ServerMenusClientTest.class.getResourceAsStream("/mod-menu/" + name + ".json")) {
            String json = new String(file.readAllBytes(), StandardCharsets.UTF_8);
            JsonObject menu = JsonParser.parseString(json).getAsJsonObject();
            menu.addProperty("menu", ++this.number);
            return menu;
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private static JsonObject text(String text) {
        JsonObject json = new JsonObject();
        json.addProperty("text", text);
        return json;
    }

    private static JsonObject button(int number, String label, String item) {
        JsonObject icon = new JsonObject();
        icon.addProperty("item", "minecraft:" + item);
        JsonObject button = new JsonObject();
        button.addProperty("button", number);
        button.add("label", text(label));
        button.add("icon", icon);
        return button;
    }

    /** As many tabs and buttons as a page has at most. */
    private JsonObject longList() {
        JsonObject menu = example("open-list");
        JsonArray tabs = new JsonArray();
        for (String tab : List.of("Alle", "CyberEnte", "Core", "Space", "Fahrzeuge", "Missionen", "Reisen")) {
            tabs.add(button(20 + tabs.size(), tab, "ender_eye"));
        }
        tabs.get(3).getAsJsonObject().addProperty("chosen", true);
        menu.add("tabs", tabs);
        JsonArray buttons = new JsonArray();
        for (int i = 0; i < 40; i++) {
            String label = i % 7 == 3 ? "Ein ziemlich langer Name f\u00fcr einen Knopf " + i : "Station " + i;
            JsonObject button = button(100 + i, label, i % 2 == 0 ? "compass" : "diamond_pickaxe");
            if (i % 5 == 1) button.addProperty("chosen", true);
            if (i % 6 == 2) button.addProperty("locked", true);
            buttons.add(button);
        }
        menu.add("buttons", buttons);
        return menu;
    }

    /** Only a text and the way back. */
    private JsonObject page() {
        JsonObject menu = example("open-page");
        menu.add("inputs", new JsonArray());
        return menu;
    }

    private JsonObject question() {
        JsonObject menu = example("open-list");
        menu.addProperty("kind", "question");
        menu.add("title", text("Party verlassen"));
        JsonArray texts = new JsonArray();
        texts.add(text("Willst du die Party wirklich verlassen? Die anderen spielen ohne dich weiter."));
        menu.add("texts", texts);
        menu.add("tabs", new JsonArray());
        JsonArray buttons = new JsonArray();
        buttons.add(button(0, "Verlassen", "red_dye"));
        buttons.add(button(1, "Bleiben", "lime_dye"));
        menu.add("buttons", buttons);
        menu.addProperty("page", 1);
        menu.addProperty("pages", 1);
        for (String part : List.of("previous", "next", "exit", "search")) menu.remove(part);
        return menu;
    }
    // endregion

    // region Player
    private static MenuScreen screen(ClientGameTestContext context) {
        return context.computeOnClient(client -> {
            check(client.gui.screen() instanceof MenuScreen, "a menu: " + client.gui.screen());
            return (MenuScreen) client.gui.screen();
        });
    }

    private static AbstractWidget widget(ContainerEventHandler parent, String label) {
        for (GuiEventListener child : parent.children()) {
            if (child instanceof ContainerEventHandler inner) {
                AbstractWidget found = widget(inner, label);
                if (found != null) return found;
            } else if (child instanceof AbstractWidget widget
                    && !(widget instanceof MenuText)
                    && widget.getMessage().getString().contains(label)) {
                return widget;
            }
        }
        return null;
    }

    /** With the real mouse. */
    private static void point(ClientGameTestContext context, String label) {
        double[] place = context.computeOnClient(client -> {
            AbstractWidget widget = widget((MenuScreen) client.gui.screen(), label);
            check(widget != null, "no " + label);
            double scale = client.getWindow().getGuiScale();
            return new double[] {
                (widget.getX() + widget.getWidth() / 2.0) * scale, (widget.getY() + widget.getHeight() / 2.0) * scale
            };
        });
        context.getInput().setCursorPos(place[0], place[1]);
        context.waitTicks(2);
    }

    private static void click(ClientGameTestContext context, String label) {
        point(context, label);
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(5);
    }

    private static void press(ClientGameTestContext context, int key) {
        context.getInput().pressKey(key);
        context.waitTicks(5);
    }

    /** The input of the test does not tell the window about Ctrl. */
    private static void pressWithControl(ClientGameTestContext context, int key, int letter) {
        context.runOnClient(
                client -> client.gui.screen().keyPressed(new KeyEvent(key, letter, InputConstants.MOD_CONTROL)));
        context.waitTicks(5);
    }

    private JsonObject answer(int count, String type) {
        check(this.answers.size() == count, count + " answers: " + this.answers);
        JsonObject last = this.answers.getLast();
        check(last.get("type").getAsString().equals(type), type + ": " + last);
        check(last.get("menu").getAsInt() == this.number, "about menu " + this.number + ": " + last);
        this.answers.clear();
        return last;
    }

    private static void clicked(JsonObject answer, int button) {
        check(answer.get("button").getAsInt() == button, "button " + button + ": " + answer);
    }
    // endregion

    private void clicksInAList(ClientGameTestContext context, Consumer<String> server) {
        context.runOnClient(client -> client.gui.setScreen(new InventoryScreen(client.player)));
        server.accept(example("open-list").toString());
        MenuScreen window = screen(context);
        point(context, "Laterne");
        context.takeScreenshot("menu-list");

        click(context, "UFO");
        check(this.answers.isEmpty(), "a locked button is silent: " + this.answers);
        click(context, "Laterne");
        click(context, "Verkaufen");
        clicked(answer(1, "click"), 2);

        // The next one comes into the same window
        server.accept(example("open-list").toString());
        check(screen(context) == window, "another window");
        click(context, "Verkaufen");
        clicked(answer(1, "click"), 1);
        server.accept("{\"type\":\"close\",\"menu\":1}");
        check(screen(context) == window, "closed by an old message");
        server.accept(close());
        context.waitTicks(5);
        isClosed(context);
        check(this.answers.isEmpty(), "the server knows it: " + this.answers);
    }

    /** As in the shop: the server ends the menu, asks the database and then sends the next one. */
    private void staysUntilTheNextMenu(ClientGameTestContext context, Consumer<String> server) {
        server.accept(example("open-list").toString());
        MenuScreen window = screen(context);
        click(context, "Verkaufen");
        answer(1, "click");
        server.accept(close());
        server.accept(example("open-list").toString());
        check(screen(context) == window, "another window");
        context.waitTicks(10);
        check(screen(context) == window, "the new menu stays");
        this.answers.clear();
        // Nobody clicked, for example because the player died
        server.accept(close());
        isClosed(context);
        check(this.answers.isEmpty(), "the server knows it: " + this.answers);
    }

    /** A dialog of the game shows what was there before it; the server has forgotten that menu. */
    private void staysAwayAfterADialog(
            ClientGameTestContext context, Consumer<String> server, TestSingleplayerContext world) {
        server.accept(example("open-list").toString());
        world.getServer().runCommand("dialog show @a {type:\"minecraft:notice\",title:\"Dialog\"}");
        context.waitForScreen(DialogScreen.class);
        context.waitTicks(5);
        answer(1, "closed");
        press(context, InputConstants.KEY_ESCAPE);
        isClosed(context);
        check(this.answers.isEmpty(), "told twice: " + this.answers);
    }

    private void keepsTheWindowAfterALink(ClientGameTestContext context, Consumer<String> server) {
        JsonObject command = new JsonObject();
        command.addProperty("action", "run_command");
        command.addProperty("command", "/help");
        MenuScreen window = clicksALink(context, server, command);
        context.waitTicks(5);
        check(screen(context) == window, "the window stays");
        click(context, "Verkaufen");
        clicked(answer(1, "click"), 1);
        context.runOnClient(client -> client.gui.setScreen(null));
        context.waitTicks(5);
        this.answers.clear();
    }

    /** A command to type opens the chat with it, and the menu is over. */
    private void typesACommand(ClientGameTestContext context, Consumer<String> server) {
        this.answers.clear();
        JsonObject command = new JsonObject();
        command.addProperty("action", "suggest_command");
        command.addProperty("command", "/home ");
        clicksALink(context, server, command);
        context.waitTicks(2);
        context.runOnClient(client -> {
            check(client.gui.screen() instanceof ChatScreen, "the chat: " + client.gui.screen());
            EditBox line = (EditBox) client.gui.screen().children().stream()
                    .filter(EditBox.class::isInstance)
                    .findFirst()
                    .orElseThrow();
            check(line.getValue().equals("/home "), "typed: " + line.getValue());
            client.gui.setScreen(null);
        });
        context.waitFor(client -> !this.answers.isEmpty());
        check(this.answers.getFirst().get("type").getAsString().equals("closed"), "the server knows it");
        this.answers.clear();
    }

    /** With the real mouse, on the first words of the window. */
    private MenuScreen clicksALink(ClientGameTestContext context, Consumer<String> server, JsonObject click) {
        JsonObject menu = example("open-list");
        JsonObject link = text("Alle Befehle");
        link.add("click_event", click);
        JsonArray texts = new JsonArray();
        texts.add(link);
        menu.add("texts", texts);
        server.accept(menu.toString());
        MenuScreen window = screen(context);
        double[] place = context.computeOnClient(client -> {
            MenuBody body = (MenuBody) window.children().stream()
                    .filter(MenuBody.class::isInstance)
                    .findFirst()
                    .orElseThrow();
            double scale = client.getWindow().getGuiScale();
            return new double[] {(body.getX() + 10) * scale, (body.getY() + 5) * scale};
        });
        context.getInput().setCursorPos(place[0], place[1]);
        context.waitTicks(2);
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        return window;
    }

    /** Around the whole screen, and only as long as the server says it. */
    private static void showsTheFrameOfAMode(ClientGameTestContext context, Consumer<String> server) {
        boolean wasHidden = context.computeOnClient(client -> {
            client.gui.setScreen(null);
            boolean isHidden = client.gui.hud.isHidden();
            if (isHidden) client.gui.hud.toggle();
            return isHidden;
        });
        int plain = edge(context, "mode-frame-none");
        for (String color : List.of("#FFD740", "#FF4B4B")) {
            server.accept("{\"type\": \"mode\", \"menu\": 0, \"color\": \"" + color + "\"}");
            int seen = edge(context, "mode-frame-" + color.substring(1));
            check(
                    distance(seen, Integer.decode(color)) < distance(plain, Integer.decode(color)) / 2,
                    color + " looks like " + Integer.toHexString(seen));
        }
        context.runOnClient(client -> ModeFrame.switchTo(false));
        check(distance(edge(context, "mode-frame-off"), plain) < SAME_COLOR, "switched off");
        context.runOnClient(client -> ModeFrame.switchTo(true));
        server.accept("{\"type\": \"mode\", \"menu\": 0}");
        check(distance(edge(context, "mode-frame-over"), plain) < SAME_COLOR, "the mode is over");
        if (wasHidden) context.runOnClient(client -> client.gui.hud.toggle());
    }

    /** The colour at the right edge, away from the chat. */
    private static int edge(ClientGameTestContext context, String name) {
        context.waitTicks(2);
        try {
            BufferedImage picture = ImageIO.read(context.takeScreenshot(name).toFile());
            return picture.getRGB(picture.getWidth() - 1, picture.getHeight() / 3) & 0xFFFFFF;
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private static int distance(int one, int other) {
        int sum = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            sum += Math.abs((one >> shift & 0xFF) - (other >> shift & 0xFF));
        }
        return sum;
    }

    private String close() {
        return "{\"type\":\"close\",\"menu\":" + this.number + "}";
    }

    private static void isClosed(ClientGameTestContext context) {
        context.runOnClient(client -> check(client.gui.screen() == null, "closed: " + client.gui.screen()));
    }

    private void fillsInAPage(ClientGameTestContext context, Consumer<String> server) {
        server.accept(example("open-page").toString());
        TestInput input = context.getInput();
        input.typeChars(" 7");
        click(context, "Größe");
        click(context, "Anzahl");
        context.takeScreenshot("menu-page");
        click(context, "Speichern");
        JsonObject answer = answer(1, "click");
        clicked(answer, 0);
        JsonObject values = answer.getAsJsonObject("values");
        check(values.get("name").getAsString().equals("Basis 7"), "the name: " + values);
        check(values.get("size").getAsString().equals("small"), "the size: " + values);
        double amount = values.get("amount").getAsDouble();
        check(amount > 30 && amount < 35 && amount * 2 == Math.rint(amount * 2), "the number: " + values);
        server.accept(question().toString());
        context.takeScreenshot("menu-question");
        press(context, InputConstants.KEY_ESCAPE);
        clicked(answer(1, "click"), 1);
    }

    private void usesTheKeys(ClientGameTestContext context, Consumer<String> server) {
        TestInput input = context.getInput();
        server.accept(longList().toString());
        for (int i = 0; i < 12; i++) press(context, InputConstants.KEY_DOWN);
        context.takeScreenshot("menu-keys");
        press(context, InputConstants.KEY_RETURN);
        int button = answer(1, "click").get("button").getAsInt();
        check(button >= 110, "far down in the list: " + button);

        server.accept(longList().toString());
        pressWithControl(context, InputConstants.KEY_F, InputConstants.KEYCODE_F);
        pressWithControl(context, InputConstants.KEY_A, InputConstants.KEYCODE_A);
        input.typeChars("ufo");
        press(context, InputConstants.KEY_RETURN);
        JsonObject search = answer(1, "click");
        clicked(search, 7);
        check(search.getAsJsonObject("values").toString().equals("{\"search\":\"ufo\"}"), "the text: " + search);

        server.accept(longList().toString());
        pressWithControl(context, InputConstants.KEY_TAB, InputConstants.KEYCODE_TAB);
        clicked(answer(1, "click"), 24);

        server.accept(longList().toString());
        press(context, InputConstants.KEY_ESCAPE);
        answer(1, "closed");
        server.accept(longList().toString());
        press(context, InputConstants.KEY_E);
        answer(1, "closed");
        isClosed(context);

        // A page tells the server, what follows does not open
        server.accept(page().toString());
        press(context, InputConstants.KEY_E);
        clicked(answer(1, "click"), 0);
        server.accept(longList().toString());
        answer(1, "closed");
        isClosed(context);
    }

    /** All scales on a usual window, then a small one. */
    private void fitsEveryScreen(ClientGameTestContext context, Consumer<String> server) {
        context.getInput().resizeWindow(1280, 960);
        for (int scale = 1; scale <= 4; scale++) {
            int wanted = scale;
            context.runOnClient(client -> {
                client.options.guiScale().set(wanted);
                client.resizeGui();
            });
            context.waitTicks(5);
            server.accept(longList().toString());
            context.takeScreenshot("menu-scale-" + scale);
        }
        // Below the size the scales are made for
        context.getInput().resizeWindow(240, 200);
        context.waitTicks(5);
        context.takeScreenshot("menu-narrow");
        this.answers.clear();
    }

    private void givesUpOnBrokenMenus(ClientGameTestContext context, Consumer<String> server) {
        context.runOnClient(client -> client.gui.setScreen(null));
        context.waitTicks(5);
        this.answers.clear();
        JsonObject broken = example("open-list");
        broken.addProperty("kind", "map");
        server.accept(broken.toString());
        answer(1, "failed");
        for (String nonsense : List.of("", "[]", "{\"type\":\"later\",\"menu\":1}")) server.accept(nonsense);
        context.runOnClient(client -> check(client.gui.screen() == null, "nothing opens"));
        check(this.answers.isEmpty(), "nothing to say: " + this.answers);
    }

    private static void check(boolean condition, String what) {
        if (!condition) throw new AssertionError(what);
    }
}
