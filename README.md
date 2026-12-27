![CyberEnte Java-Addon](images/banner.png)

> CyberEnte Java-Addon – Fabric-Mod für die Java Edition von Minecraft. Für den CyberEnte-Server.

[![Release](https://img.shields.io/github/v/release/keksgauner/minecraft-cyberente-java-addon?label=Release&style=for-the-badge)](https://github.com/keksgauner/minecraft-cyberente-java-addon/releases/latest)
[![Build](https://img.shields.io/github/actions/workflow/status/keksgauner/minecraft-cyberente-java-addon/ci.yaml?branch=master&label=Build&style=for-the-badge)](https://github.com/keksgauner/minecraft-cyberente-java-addon/actions)
[![Lizenz](https://img.shields.io/github/license/keksgauner/minecraft-cyberente-java-addon?label=Lizenz&style=for-the-badge)](LICENSE)

![Das Kampfauto auf einer Wiese](images/battle-car.png)

## 📦 Inhalt

| | Überall (Einzelspieler, Fabric-Server) |
|---|---|
| 🚗 | [Sechs Autos in 12 Farben](docs/cars.md): craften, fahren, umfärben |
| 🦷 | [Kampfauto](docs/battle-car.md): rammt Mobs und beißt zu |

| | Auf dem CyberEnte-Server |
|---|---|
| 🛞 | [Autos und Boote des Servers](docs/server-cars.md) sehen lebendiger aus: Räder drehen und lenken, alles neigt sich in Kurven |
| 🔔 | Der Server sagt dir, wenn es eine neue Version der Mod gibt |

`/cyberentemod` zeigt die installierte Version.

## 📥 Installation

1. [Fabric](https://fabricmc.net/use/installer/) für Minecraft 26.3 installieren (Java 25).
2. Diese zwei Dateien in den `mods`-Ordner legen:
   - [Fabric API](https://modrinth.com/mod/fabric-api)
   - [`CyberEnte-fabric-<Version>-mc<Minecraft>.jar`](https://github.com/keksgauner/minecraft-cyberente-java-addon/releases/latest)
3. Beim Aktualisieren die alte `CyberEnte-…fabric….jar` löschen. Autos in deinen Welten bleiben.

**Wer braucht die Mod?** Auf dem CyberEnte-Server nur du selbst, und auch das ist freiwillig. Auf einem eigenen Fabric-Server der
Server und alle Spieler.

## 🔨 Rezepte

<img src="images/recipes/vehicle_classic.svg" alt="Rezept: Klassisches Auto" width="400">
<img src="images/recipes/vehicle_sports.svg" alt="Rezept: Sportwagen" width="400">
<img src="images/recipes/vehicle_sedan.svg" alt="Rezept: Limousine" width="400">
<img src="images/recipes/vehicle_compact.svg" alt="Rezept: Kleinwagen" width="400">
<img src="images/recipes/vehicle_van.svg" alt="Rezept: Bus" width="400">
<img src="images/recipes/vehicle_rover.svg" alt="Rezept: Raumauto" width="400">
<img src="images/recipes/vehicle_battle.svg" alt="Rezept: Kampfauto" width="400">

## 📚 Mehr

[Entwickeln](docs/development.md) ·
[Bedrock-Addon](https://github.com/keksgauner/minecraft-cyberente-bedrock-addon) · [Wie alles zusammenhängt](https://github.com/keksgauner/minecraft-cyberente/blob/master/docs/architecture.md)

## 🧪 Selbst bauen

Mit JDK 25:

```bash
./gradlew build        # build/libs/CyberEnte-fabric-*.jar, mit Tests auf einem Testserver
./gradlew runServer    # Testserver zum Ausprobieren
./gradlew runClient    # das Spiel mit der Mod
```

## 👥 Autoren

🐤 [@CyberEnte](https://www.github.com/cyberente) · 🍪 [@KeksGauner](https://www.github.com/keksgauner)
