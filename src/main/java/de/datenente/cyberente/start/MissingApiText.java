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

import java.util.Locale;

/** What the window says. The language files of the game are not loaded yet. */
record MissingApiText(String title, String message, String download, String folder, String quit) {

    static MissingApiText of(Locale language, String minecraft) {
        if (language.getLanguage().equals(Locale.GERMAN.getLanguage())) {
            return new MissingApiText(
                    "Die Fabric API fehlt.",
                    "Die CyberEnte-Mod braucht sie. Lade die Datei für Minecraft " + minecraft
                            + " herunter, lege sie in den mods-Ordner und starte das Spiel neu.",
                    "Fabric API herunterladen",
                    "mods-Ordner öffnen",
                    "Beenden");
        }
        return new MissingApiText(
                "The Fabric API is missing.",
                "The CyberEnte mod needs it. Download the file for Minecraft " + minecraft
                        + ", put it into the mods folder and start the game again.",
                "Download Fabric API",
                "Open mods folder",
                "Quit");
    }

    static String download(String minecraft) {
        return "https://modrinth.com/mod/fabric-api/versions?g=" + minecraft + "&l=fabric";
    }
}
