# 🦆 CyberEnte Java-Add-on

[![Build](https://img.shields.io/github/actions/workflow/status/keksgauner/minecraft-cyberente-java-addon/ci.yaml?branch=master&label=Build&style=for-the-badge)](https://github.com/keksgauner/minecraft-cyberente-java-addon/actions)
[![Release](https://img.shields.io/github/v/release/keksgauner/minecraft-cyberente-java-addon?include_prereleases&label=Release&style=for-the-badge)](https://github.com/keksgauner/minecraft-cyberente-java-addon/releases)
[![Java](https://img.shields.io/badge/Java-25+-orange?style=for-the-badge&logo=openjdk)](https://jdk.java.net/25/)
[![License](https://img.shields.io/github/license/keksgauner/minecraft-cyberente-java-addon?style=for-the-badge)](https://github.com/keksgauner/minecraft-cyberente-java-addon/blob/master/LICENSE)

> 🛠️ Eine **Fabric-Mod für Minecraft** (Java Edition), gemacht für den privaten CyberEnte-Server.

![Das Kampfauto auf einer Wiese](images/battle-car.png)

**Stand:** frühe Version. Homes, Flaggen und mehr stecken im [Paper-Plugin](https://github.com/keksgauner/minecraft-cyberente),
nicht in dieser Mod. Für die Bedrock Edition gibt es ein eigenes
[Add-on](https://github.com/keksgauner/minecraft-cyberente-bedrock-addon).

---

## 📦 Funktionen

- 🚗 Kampfauto, das Mobs rammt und beißt
- 👋 Begrüßt Spieler beim Betreten des Servers
- ℹ️ `/cyberente` zeigt die installierte Version

---

## 🚗 Kampfauto

| Taste | Wirkung |
|---|---|
| Rechtsklick mit dem Item | Auto hinstellen |
| Rechtsklick auf das Auto | einsteigen (2 Plätze, der erste fährt) |
| **W / S** | Gas / Bremse und rückwärts |
| **A / D** | lenken |
| **Leertaste** | zubeißen: Das Maul reißt auf, schießt vor und schnappt zu. 5 Herzen Schaden, trifft Mobs bis etwa 2 Blöcke vor dem Auto, einmal pro Sekunde |
| **Schleichen** | aussteigen |

- **Rammen:** Ab 14 km/h verletzt das Auto Mobs, die ihm im Weg stehen. Bei Vollgas (54 km/h) sind es 12 Herzen, das reicht
  für einen Zombie. Beute und Erfahrung gehören dem Fahrer.
- **Sicher sind** gezähmte Tiere, Dorfbewohner und andere Spieler.
- **Abbauen:** mit ein paar Schlägen, das Auto fällt als Item heraus. Der Fahrer kann es nicht selbst beschädigen.
- Es fährt einen Block hohe Stufen hoch und ist im Wasser langsam.

**Rezept** (Werkbank), im Kreativmodus unter „Kampf“:

| | | |
|:-:|:-:|:-:|
| Eisenschwert | Glas | Eisenschwert |
| Eisenbarren | Redstoneblock | Eisenbarren |
| Leder | | Leder |

---

## ✅ Voraussetzungen

- ☕ **Java 25** oder neuer
- 🧵 **[Fabric](https://fabricmc.net/use/installer/)** für Minecraft 26.2 (auf Paper läuft die Mod nicht)
- 🔌 **[Fabric API](https://modrinth.com/mod/fabric-api)**

Auf einem Server brauchen **Server und alle Spieler** die Mod. Im Einzelspieler läuft sie auch.

---

## 📥 Installation

1. Lade die neueste Version von der [**Releases-Seite**](https://github.com/keksgauner/minecraft-cyberente-java-addon/releases) herunter.
2. Kopiere die `CyberEnte-fabric.jar` und die Fabric API in den `mods`-Ordner des Servers und jedes Spielers.
3. Starte Server und Spiel neu.

Eine alte `CyberEnte-Addon-fabric.jar` vorher entfernen, ihr Inhalt steckt jetzt hier drin. Autos in
bestehenden Welten bleiben erhalten.

---

## 🧪 Kompilieren aus dem Quellcode

```bash
git clone https://github.com/keksgauner/minecraft-cyberente-java-addon.git
cd minecraft-cyberente-java-addon
./gradlew build              # baut, formatiert, testet die Regeln und das Auto auf einem Testserver
./gradlew runClientGameTest  # startet das Spiel, fährt das Auto mit echten Tasten und macht Bilder
```

Die fertige Mod liegt danach in `build/libs/CyberEnte-fabric.jar`.

| Ordner in `src/main/java/de/datenente/cyberente` | Inhalt |
|---|---|
| `CyberEnte.java` | Start der Mod, verbindet die Funktionen mit Fabric |
| `cars/` | Das Auto: Fahren (`CarPhysics`), Schaden (`CarRam`, `RamDamage`), Animationen (`StrikeAnimation`, `WheelAnimation`), Item und Registrierung |
| `info/` | Befehl `/cyberente` |
| `welcome/` | Begrüßung |

Die Darstellung liegt in `src/client`, die Tests in `src/test` und `src/gametest`.

---

## 🚀 Neue Version veröffentlichen

`version` in `gradle.properties` erhöhen und nach `master` bringen. GitHub baut die Mod dann selbst, setzt den Tag
`v<Version>` und erstellt das Release. Versionen mit Zusatz (`1.0-SNAPSHOT`) werden Vorabversionen.

---

## 👥 Autoren

- 🐤 [@CyberEnte](https://www.github.com/cyberente)
- 🍪 [@KeksGauner](https://www.github.com/keksgauner)
