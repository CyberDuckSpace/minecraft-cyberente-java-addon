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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import de.datenente.cyberente.client.menus.MenuReader.Message;
import de.datenente.cyberente.client.menus.ServerMenu.Input;
import de.datenente.cyberente.client.menus.ServerMenu.Kind;
import io.netty.buffer.Unpooled;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The examples in {@code resources/mod-menu} are the same in the tests of CyberEnte Core. */
class MenuMessagesTest {

    @BeforeAll
    static void start() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static String example(String name) throws Exception {
        try (var file = MenuMessagesTest.class.getResourceAsStream("/mod-menu/" + name + ".json")) {
            return new String(file.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static ServerMenu read(String json) {
        return new MenuReader(JsonOps.INSTANCE).menu(Message.of(json));
    }

    @Test
    void readsAList() throws Exception {
        ServerMenu menu = read(example("open-list"));
        assertEquals(7, menu.number());
        assertEquals(Kind.LIST, menu.kind());
        assertEquals("Shop", menu.title().getString());
        assertEquals("Willkommen", menu.texts().getFirst().getString());
        assertTrue(menu.tabs().getFirst().chosen());
        assertNull(menu.tabs().getLast().icon());
        assertEquals("5 Coins", menu.buttons().getFirst().hint().getString());
        assertEquals("minecraft:lantern", menu.buttons().getFirst().icon().item());
        assertTrue(menu.buttons().getLast().locked());
        assertArrayEquals(new byte[] {1, 2, 3}, menu.buttons().getLast().icon().data());
        assertEquals(List.of(2, 3), List.of(menu.page(), menu.pages()));
        assertEquals(
                List.of(4, 5), List.of(menu.previous().number(), menu.next().number()));
        assertTrue(menu.exit().closes());
        assertEquals(menu.exit(), menu.onEscape());
        assertEquals(7, menu.search().start().number());
        assertEquals("auto", menu.search().field().initial());
    }

    @Test
    void readsInputs() throws Exception {
        ServerMenu menu = read(example("open-page"));
        assertTrue(menu.isPage());
        assertNull(menu.search());
        assertNull(menu.next());
        List<Input> inputs = menu.inputs();
        assertEquals("Basis", inputs.getFirst().initial());
        assertEquals(16, ((Input.Text) inputs.getFirst()).max());
        assertEquals(
                "Groß",
                ((Input.Choice) inputs.get(1)).options().getLast().label().getString());
        assertEquals(0.5f, ((Input.Range) inputs.getLast()).step());
        assertEquals(8f, inputs.getLast().initial());
    }

    @Test
    void readsTheEnd() throws Exception {
        Message close = Message.of(example("close"));
        assertEquals(Message.CLOSE, close.type());
        assertEquals(7, close.menu());
    }

    @Test
    void readsTheColourOfAMode() throws Exception {
        String mode = example("mode");
        assertEquals(Message.MODE, Message.of(mode).type());
        assertEquals(0xFFD740, Message.of(mode).color());
        assertNull(Message.of(mode.replace("#FFD740", "yellow")).color());
        assertNull(Message.of("{\"type\": \"mode\", \"menu\": 0}").color());
    }

    @Test
    void writesAnswers() throws Exception {
        Map<String, Object> values = Map.of("name", "Mond \"1\"", "size", "small", "amount", 2.5f);
        assertEquals(json(example("click")), json(MenuAnswer.click(8, 0, values)));
        assertEquals(json(example("closed")), json(MenuAnswer.closed(7)));
        assertEquals(json(example("failed")), json(MenuAnswer.failed(7)));
    }

    private static Object json(String text) {
        return JsonParser.parseString(text);
    }

    /** A later server may tell more. */
    @Test
    void ignoresWhatItDoesNotKnow() throws Exception {
        String more = example("open-list").replace("\"columns\": 2", "\"columns\": 2, \"later\": {\"a\": [1]}");
        assertEquals("Shop", read(more).title().getString());
    }

    @Test
    void refusesWhatIsNotRight() throws Exception {
        String list = example("open-list");
        for (String wrong : List.of(
                list.replace("\"kind\": \"list\"", "\"kind\": \"map\""),
                list.replace("\"title\"", "\"other\""),
                list.replace("\"exit\"", "\"other\""),
                list.replace("\"AQID\"", "\"?\""),
                list.replace("\"type\": \"text\"", "\"type\": \"picture\""),
                list.replace("{\"text\": \"Laterne\"}", "{}"))) {
            assertFalse(wrong.equals(list));
            assertThrows(RuntimeException.class, () -> read(wrong), wrong);
        }
        assertThrows(RuntimeException.class, () -> Message.of("[]"));
        assertThrows(RuntimeException.class, () -> Message.of("{\"type\": \"open\"}"));
    }

    /** The same menu keeps its place, another one starts at the top. */
    @Test
    void knowsTheSameMenuAgain() throws Exception {
        String list = example("open-list");
        ServerMenu menu = read(list);
        assertTrue(read(list.replace("\"page\": 2", "\"page\": 3")).continues(menu));
        assertFalse(read(list.replace("\"Shop\"", "\"Bank\"")).continues(menu));
    }

    @Test
    void theMessageIsTheWholePacket() {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        MenuAnswerPayload.CODEC.encode(buffer, new MenuAnswerPayload("{\"a\":\"ä\"}"));
        assertEquals("{\"a\":\"ä\"}", buffer.toString(StandardCharsets.UTF_8));
        assertEquals("{\"a\":\"ä\"}", MenuPayload.CODEC.decode(buffer).json());
        assertEquals(0, buffer.readableBytes());
    }
}
