# 🖥️ Menüs des CyberEnte-Servers

Mit der Mod öffnen sich die Menüs des Servers in einem eigenen Fenster. In `/settings` kannst du stattdessen Formular, Inventar oder
Chat wählen; `/settings menu mod` stellt das Fenster wieder ein. Ohne die Mod und auf anderen Servern ändert sich nichts.

| Taste | |
|---|---|
| Pfeile, Tab, Enter | Knopf aussuchen und drücken |
| Esc | Zurück, im ersten Menü schließen |
| E (Inventar) | Alles schließen |
| Bild auf, Bild ab | Scrollen, am Ende blättern |
| Strg+F | Suchen, Enter startet die Suche |
| Strg+Tab | Nächster Reiter, mit Umschalt der vorige |

Ein Schloss heißt: geht gerade nicht. Warum, steht beim Drüberfahren. Der Sprachausgabe des Spiels sagt das Fenster Titel, Texte und
Zustand der Knöpfe.

## Inventare

Auch Inventare mit echten Items sehen so aus: Verkaufen, Lager, Stationskiste, Frachtbox, Verladekiste, Laderaum, Upgrade-Bank, Rucksack und Menüs als „Inventar“.
Nur das Aussehen ist anders, Klicken, Umschalt-Klick, Ziehen und Zifferntasten gehen wie bei einer Truhe. Andere Truhen bleiben, wie sie sind.

Der Server markiert den Titel (`insertion` = `cyberente:window/1`, in Core `OwnWindow`). `MenuScreensMixin` fragt `ServerWindows`, bevor das Spiel die Truhe
öffnet, `WindowScreen` zeichnet sie. Eine Marke mit anderer Version bleibt eine normale Truhe.

## Rand in Admin-Modi

Ist auf dem Server ein besonderer Modus an, leuchtet der Rand des Bildschirms: gelb bei `/build`, rot bei `/vanish` und anderen.
Ausschalten: in Mod Menu bei den Einstellungen der Mod, oder in `config/cyberente.json` mit `"modeFrame": false`. Code: `modes/ModeFrame`.

## So funktioniert es

Code: `src/client/java/de/datenente/cyberente/client/menus`

1. **Melden:** Die Mod registriert den Kanal `cyberente:menu/1`. Die Zahl ist die Version: Kennt der Server sie nicht, zeigt er Formulare.
2. **Menü:** Der Server schickt es als JSON (UTF-8, ohne Länge davor). `MenuReader` liest es, `ServerMenus` zeigt es in `MenuScreen`. Ein
   offenes Fenster bleibt stehen und bekommt nur neuen Inhalt; ist es dasselbe Menü, bleiben Scrollen, Auswahl und Eingaben.
   Beendet der Server ein Menü nach einem Klick, wartet das Fenster noch 6 Ticks auf das nächste: Viele Menüs fragen erst die Datenbank.
3. **Antwort** über `cyberente:menu_answer/1`: nur die Nummern von Menü und Knopf und die Eingaben. Was ein Knopf tut, weiß nur der Server.

| Nachricht | Von | Inhalt |
|---|---|---|
| `open` | Server | `menu` (Nummer), `kind` (`list`, `page`, `text`, `question`), `title`, `texts`, `inputs`, `tabs`, `buttons`, `columns`, `page`, `pages`, dazu `previous`, `next`, `exit`, `search`, wenn es sie gibt |
| `close` | Server | Das Menü `menu` ist zu Ende |
| `mode` | Server | Gehört zu keinem Menü: `color` (`#FFD740`) zeigt den [Rand](#rand-in-admin-modi), ohne `color` ist er weg |
| `click` | Mod | `menu`, `button`, `values` |
| `closed` | Mod | Der Spieler hat es geschlossen |
| `failed` | Mod | Die Mod kann es nicht lesen, der Server zeigt das Formular |

- **Knopf:** `button` (Nummer), `label`, `hint`, `icon`, `chosen`, `locked`, `closes`. Texte sind Text-Komponenten.
- **Bild:** `item` ist ein Item des Spiels, `data` das genaue Item (NBT, gzip, Base64). Fehlt sein Modell, weil das Resource-Pack nicht geladen
  ist, gilt `item`.
- **Eingaben:** `text`, `choice` und `range`.
- **Grenzen:** 512 KiB vom Server, 16 KiB von der Mod, höchstens 200 Teile je Liste.

**Befehle in Texten:** Ein Klick auf einen Befehl zum Eintippen öffnet den Chat damit. Dass die Mod das kann, sagt sie mit dem Kanal
`cyberente:window_commands/1`; ohne ihn schreibt der Server den Befehl in den Chat.

Unbekannte Felder übergeht die Mod. Beispiele, mit denen beide Seiten testen, liegen in `src/test/resources/mod-menu`, dieselben wie in Core.
