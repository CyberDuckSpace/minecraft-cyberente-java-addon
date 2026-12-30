# CyberEnte Java-Addon – Regeln für Agenten

Es gelten die [harten Regeln](https://github.com/CyberDuckSpace/minecraft-cyberente/blob/master/docs/agents/rules.md) und
[Konventionen](https://github.com/CyberDuckSpace/minecraft-cyberente/blob/master/docs/agents/conventions.md) von CyberEnte.
Hier steht nur, was dieses Repo betrifft.

- **Inhalt:** Fabric-Mod für Minecraft Java, das Gegenstück zum Bedrock-Addon. Läuft ohne das Paper-Plugin.
- **Version:** nur in `gradle.properties`. Eine neue Version auf `master` löst das Release aus.
- **Aufbau:** ein Paket je Feature. `CyberEnte` kennt keine Feature-Details, `src/client` nur die Darstellung.
- **IDs bleiben:** `cyberente_addon:battle_car` nie ändern, sonst verlieren Welten ihre Autos.
- **Tests:** `./gradlew build` (Regeln und Testserver) und `./gradlew runClientGameTest` (startet das Spiel und fährt das Auto).
