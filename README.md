# 🦆 CyberEnte Java-Add-on (Fabric)

[![Build](https://img.shields.io/github/actions/workflow/status/keksgauner/minecraft-cyberente-java-addon-fabric/ci.yaml?branch=master&label=Build&style=for-the-badge)](https://github.com/keksgauner/minecraft-cyberente-java-addon-fabric/actions)
[![Release](https://img.shields.io/github/v/release/keksgauner/minecraft-cyberente-java-addon-fabric?label=Release&style=for-the-badge)](https://github.com/keksgauner/minecraft-cyberente-java-addon-fabric/releases)
[![Java](https://img.shields.io/badge/Java-25+-orange?style=for-the-badge&logo=openjdk)](https://jdk.java.net/25/)

> 🛠️ Inhalte von CyberEnte für die **Minecraft Java Edition**, als Fabric-Mod. Den Anfang macht ein **Kampfauto**, das Mobs rammt.

![Das Kampfauto auf einer Wiese](images/battle-car.png)

**Stand:** frühe Version. Für die Bedrock Edition gibt es ein eigenes
[Add-on](https://github.com/keksgauner/minecraft-cyberente-bedrock-addon).

---

## 🚗 Kampfauto

| Taste | Wirkung |
|---|---|
| Rechtsklick mit dem Item | Auto hinstellen |
| Rechtsklick auf das Auto | einsteigen (2 Plätze, der erste fährt) |
| **W / S** | Gas / Bremse und rückwärts |
| **A / D** | lenken |
| **Leertaste** | Ramme ausfahren: 5 Herzen Schaden, trifft Mobs bis etwa 2 Blöcke vor dem Auto, einmal pro Sekunde |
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

## 📥 Installation

1. Installiere [Fabric](https://fabricmc.net/use/installer/) für **Minecraft 26.2**.
2. Lade die `CyberEnte-Addon-fabric.jar` von der
   [**Releases-Seite**](https://github.com/keksgauner/minecraft-cyberente-java-addon-fabric/releases) herunter.
3. Lege sie zusammen mit der [Fabric API](https://modrinth.com/mod/fabric-api) in den `mods`-Ordner und starte das Spiel.

Im Einzelspieler reicht das. Auf einem Fabric-Server brauchen **Server und alle Spieler** das Add-on. Auf Paper-Servern läuft
es nicht.

---

## 🧪 Selbst bauen

```bash
./gradlew build              # baut, formatiert, testet die Regeln und das Auto auf einem Testserver
./gradlew runClientGameTest  # startet das Spiel, fährt das Auto mit echten Tasten und macht Bilder
```

Das fertige Add-on liegt danach in `build/libs/CyberEnte-Addon-fabric.jar`. Du brauchst JDK 25.

| Ordner | Inhalt |
|---|---|
| `src/main/java/…/addon/cars` | Das Auto: Fahren (`CarPhysics`), Schaden (`CarRam`, `RamDamage`), Item und Registrierung |
| `src/client/java` | Darstellung |
| `src/main/resources` | Modelle, Texte, Rezept |
| `src/test`, `src/gametest` | Tests ohne und mit Spiel |

---

## 🚀 Neue Version veröffentlichen

`version` in `gradle.properties` erhöhen und nach `master` bringen. GitHub baut das Add-on dann selbst, setzt den Tag
`v<Version>` und erstellt das Release mit Änderungsliste.

---

## 👥 Autoren

- 🐤 [@CyberEnte](https://www.github.com/cyberente)
- 🍪 [@KeksGauner](https://www.github.com/keksgauner)
