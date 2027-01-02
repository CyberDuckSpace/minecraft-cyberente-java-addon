![CyberEnte Java-Addon](images/banner.png)

> CyberEnte Java-Addon – Fabric-Mod für die Java Edition von Minecraft. Für den CyberEnte-Server.

[![Release](https://img.shields.io/github/v/release/CyberDuckSpace/minecraft-cyberente-java-addon?label=Release&style=for-the-badge)](https://github.com/CyberDuckSpace/minecraft-cyberente-java-addon/releases/latest)
[![Build](https://img.shields.io/github/actions/workflow/status/CyberDuckSpace/minecraft-cyberente-java-addon/ci.yaml?branch=master&label=Build&style=for-the-badge)](https://github.com/CyberDuckSpace/minecraft-cyberente-java-addon/actions)
[![Lizenz](https://img.shields.io/github/license/CyberDuckSpace/minecraft-cyberente-java-addon?label=Lizenz&style=for-the-badge)](LICENSE)

![Das Kampfauto auf einer Wiese](images/battle-car.png)

## 📦 Inhalt

| | Überall (Einzelspieler, Fabric-Server) |
|---|---|
| 🚗 | [Sechs Autos in 12 Farben](docs/cars.md): craften, fahren, umfärben |
| 🦷 | [Kampfauto](docs/battle-car.md): rammt Mobs und beißt zu |

| | Auf dem CyberEnte-Server |
|---|---|
| 🛞 | [Autos und Boote des Servers](docs/server-cars.md) sehen lebendiger aus: Räder und Lenkrad drehen sich, Scheinwerfer, Bremslichter und Auspuffwolken, weichere Bewegung |
| 🛸 | [UFO und Raumschiffe](docs/server-ships.md) leuchten und haben Triebwerksfeuer, auch ohne Resource-Pack mit eigenem Modell |
| 🎒 | Kreativinventar auf dem CyberEnte-Server: Der Reiter „CyberEnte-Server“ zeigt UFO, Fahrzeuge und alle anderen Items des Servers ([mehr](docs/server-items.md)) |
| 🖥️ | [Menüs des Servers](docs/server-menus.md) öffnen sich in einem eigenen Fenster im Stil eines Raumschiffs, mit Suche, Reitern und Tastatur; auch Lager, Verkauf und andere Inventare sehen so aus |
| 🟡 | [Leuchtender Rand](docs/server-menus.md#rand-in-admin-modi), solange ein Admin-Modus an ist, abschaltbar |
| 🏷️ | Namen über dem Kopf sehen auf CyberEnte aus wie in der Spielerliste, auch mit Verlauf und Regenbogen |
| 🔔 | Der Server sagt dir, wenn es eine neue Version der Mod gibt |

🔄 Die Mod [aktualisiert sich auf Wunsch selbst](docs/updates.md), mit geprüfter Signatur.

`/cyberentemod` zeigt die installierte Version.

## 📥 Installation

1. [Fabric](https://fabricmc.net/use/installer/) für Minecraft 26.3 installieren (Java 25).
2. Diese zwei Dateien in den `mods`-Ordner legen:
   - [Fabric API](https://modrinth.com/mod/fabric-api)
   - [`CyberEnte-fabric-<Version>-mc<Minecraft>.jar`](https://github.com/CyberDuckSpace/minecraft-cyberente-java-addon/releases/latest)
   Fehlt die Fabric API, sagt es dir ein Fenster beim Start, mit Knopf zum Herunterladen.
3. Steht die Mod nicht in der Liste von Mod Menu und Minecraft startet trotzdem, liegt die Datei im falschen Ordner: Im Launcher beim Fabric-Profil den Ordner öffnen, dort
   gehört sie in `mods`. Ihr Name muss auf `.jar` enden, nicht auf `.zip` oder `.disabled`.
4. Gibt es eine neue Version, fragt dich ein Fenster auf dem Titelbild ([mehr](docs/updates.md)). Tauschst du die Datei von Hand, lösche die alte
   `CyberEnte-…fabric….jar`. Autos in deinen Welten bleiben.

**Wer braucht die Mod?** Auf dem CyberEnte-Server nur du selbst, und auch das ist freiwillig. Auf einem eigenen Fabric-Server der
Server und alle Spieler.

## 📚 Mehr

[Rezepte](docs/recipes.md) · [Entwickeln](docs/development.md) ·
[Bedrock-Addon](https://github.com/CyberDuckSpace/minecraft-cyberente-bedrock-addon) · [Wie alles zusammenhängt](https://github.com/CyberDuckSpace/minecraft-cyberente/blob/master/docs/architecture.md)

## 🧪 Selbst bauen

Mit JDK 25:

```bash
./gradlew build        # build/libs/CyberEnte-fabric-*.jar, mit Tests auf einem Testserver
./gradlew runServer    # Testserver zum Ausprobieren
./gradlew runClient    # das Spiel mit der Mod
```

## 👥 Autoren

🐤 [@CyberEnte](https://www.github.com/cyberente) · 🍪 [@KeksGauner](https://www.github.com/keksgauner)
