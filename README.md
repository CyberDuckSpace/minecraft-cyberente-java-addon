![CyberEnte Java-Addon](images/banner.png)

> CyberEnte Java-Addon – Fabric-Mod für die Java Edition von Minecraft. Für den CyberEnte-Server.

[![Release](https://img.shields.io/github/v/release/keksgauner/minecraft-cyberente-java-addon?label=Release&style=for-the-badge)](https://github.com/keksgauner/minecraft-cyberente-java-addon/releases/latest)
[![Build](https://img.shields.io/github/actions/workflow/status/keksgauner/minecraft-cyberente-java-addon/ci.yaml?branch=master&label=Build&style=for-the-badge)](https://github.com/keksgauner/minecraft-cyberente-java-addon/actions)
[![Lizenz](https://img.shields.io/github/license/keksgauner/minecraft-cyberente-java-addon?label=Lizenz&style=for-the-badge)](LICENSE)

![Das Kampfauto auf einer Wiese](images/battle-car.png)

## 📦 Inhalt

- 🚗 [Sechs Autos in 12 Farben](docs/cars.md) zum Craften, Fahren und Umfärben
- 🦷 [Kampfauto](docs/battle-car.md), das Mobs rammt und beißt
- 🛞 [Autos und Boote des CyberEnte-Servers](docs/server-cars.md), die Autos mit drehenden und lenkenden Rädern
- 👋 Begrüßung beim Betreten des Servers
- ℹ️ `/cyberentemod` zeigt die installierte Version

## 📥 Installation

1. Installiere [Fabric](https://fabricmc.net/use/installer/) für Minecraft 26.3 (Java 25) und die
   [Fabric API](https://modrinth.com/mod/fabric-api).
2. Lege [`CyberEnte-fabric-<Version>-mc<Minecraft>.jar`](https://github.com/keksgauner/minecraft-cyberente-java-addon/releases/latest) in den
   `mods`-Ordner. Auf einem Fabric-Server brauchen der Server und alle Spieler die Mod. Für die Autos des
   CyberEnte-Servers reicht sie beim Spieler.

Beim Aktualisieren die alte Datei löschen (`CyberEnte-fabric….jar` oder `CyberEnte-Addon-fabric.jar`). Autos in bestehenden Welten bleiben erhalten.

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
