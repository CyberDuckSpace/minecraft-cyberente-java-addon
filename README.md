![CyberEnte Java-Add-on](images/banner.png)

> CyberEnte Java-Add-on – Fabric-Mod für Minecraft: Kampfauto, Begrüßung und mehr. Für den CyberEnte-Server.

[![Release](https://img.shields.io/github/v/release/keksgauner/minecraft-cyberente-java-addon?label=Release&style=for-the-badge)](https://github.com/keksgauner/minecraft-cyberente-java-addon/releases/latest)
[![Build](https://img.shields.io/github/actions/workflow/status/keksgauner/minecraft-cyberente-java-addon/ci.yaml?branch=master&label=Build&style=for-the-badge)](https://github.com/keksgauner/minecraft-cyberente-java-addon/actions)
[![Lizenz](https://img.shields.io/github/license/keksgauner/minecraft-cyberente-java-addon?label=Lizenz&style=for-the-badge)](LICENSE)

![Das Kampfauto auf einer Wiese](images/battle-car.png)

## 📥 Installation

1. Installiere [Fabric](https://fabricmc.net/use/installer/) für Minecraft 26.2 (Java 25) und die
   [Fabric API](https://modrinth.com/mod/fabric-api).
2. Lege [`CyberEnte-fabric.jar`](https://github.com/keksgauner/minecraft-cyberente-java-addon/releases/latest) in den
   `mods`-Ordner. Auf einem Fabric-Server brauchen der Server und alle Spieler die Mod.

Eine alte `CyberEnte-Addon-fabric.jar` vorher entfernen. Autos in bestehenden Welten bleiben erhalten.

## 📚 Mehr

[Kampfauto: Steuerung und Rezept](docs/battle-car.md) · [Entwickeln](docs/development.md) ·
[Bedrock-Add-on](https://github.com/keksgauner/minecraft-cyberente-bedrock-addon) · [Wie alles zusammenhängt](https://github.com/keksgauner/minecraft-cyberente/blob/master/docs/architecture.md)

## 🧪 Selbst bauen

Mit JDK 25:

```bash
./gradlew build        # build/libs/CyberEnte-fabric.jar, mit Tests auf einem Testserver
./gradlew runServer    # Testserver zum Ausprobieren
./gradlew runClient    # das Spiel mit der Mod
```

## 👥 Autoren

🐤 [@CyberEnte](https://www.github.com/cyberente) · 🍪 [@KeksGauner](https://www.github.com/keksgauner)
