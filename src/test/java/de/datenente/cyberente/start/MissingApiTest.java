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
package de.datenente.cyberente.start;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.JButton;
import javax.swing.JPanel;
import org.junit.jupiter.api.Test;

class MissingApiTest {

    @Test
    void speaksTheLanguageOfTheComputer() {
        assertEquals(
                "Die Fabric API fehlt.",
                MissingApiText.of(Locale.GERMANY, "26.3").title());
        assertEquals(
                "The Fabric API is missing.",
                MissingApiText.of(Locale.FRANCE, "26.3").title());
        assertTrue(MissingApiText.of(Locale.GERMANY, "26.3").message().contains("26.3"));
    }

    @Test
    void leadsToTheVersionOfTheGame() {
        assertEquals("https://modrinth.com/mod/fabric-api/versions?g=26.3&l=fabric", MissingApiText.download("26.3"));
    }

    @Test
    void everyButtonDoesItsPart() {
        List<String> done = new ArrayList<>();
        JPanel content = MissingApiWindow.content(
                MissingApiText.of(Locale.GERMANY, "26.3"),
                () -> done.add("download"),
                () -> done.add("folder"),
                () -> done.add("quit"));
        JPanel buttons = (JPanel) content.getComponent(2);
        for (int i = 0; i < buttons.getComponentCount(); i++) ((JButton) buttons.getComponent(i)).doClick();
        assertEquals(List.of("download", "folder", "quit"), done);
    }

    @Test
    void startsWithTheSameJava() {
        List<String> command = FabricApiCheck.command("mod.jar", "26.3", Path.of("mods"));
        assertTrue(Files.isExecutable(Path.of(command.getFirst())), command.getFirst());
        assertEquals(MissingApiWindow.class.getName(), command.get(3));
    }
}
