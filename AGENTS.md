# CyberEnte Java-Add-on (Fabric) – Regeln für Agenten

Es gelten die [harten Regeln](https://github.com/keksgauner/minecraft-cyberente/blob/master/docs/agents/rules.md) und
[Konventionen](https://github.com/keksgauner/minecraft-cyberente/blob/master/docs/agents/conventions.md) von CyberEnte.
Hier steht nur, was dieses Repo betrifft.

- **Eigenständig:** Inhalte für die Java Edition, das Gegenstück zum Bedrock-Add-on. Läuft ohne das Paper-Plugin und neben
  der CyberEnte-Mod.
- **Version:** nur in `gradle.properties`. Eine neue Version auf `master` löst das Release aus.
- **Aufbau:** ein Paket je Feature. `CyberEnteAddon` kennt keine Feature-Details, `src/client` nur die Darstellung.
- **IDs bleiben:** `cyberente_addon` und `battle_car` nie ändern, sonst verlieren Welten ihre Autos.
- **Tests:** `./gradlew build` (Regeln und Testserver) und `./gradlew runClientGameTest` (startet das Spiel und fährt das Auto).
