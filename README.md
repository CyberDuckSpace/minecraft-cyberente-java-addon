# 🦆 CyberEnte-Mod

[![Build](https://img.shields.io/github/actions/workflow/status/keksgauner/minecraft-cyberente-mod/ci.yaml?branch=master&label=Build&style=for-the-badge)](https://github.com/keksgauner/minecraft-cyberente-mod/actions)
[![Release](https://img.shields.io/github/v/release/keksgauner/minecraft-cyberente-mod?include_prereleases&label=Release&style=for-the-badge)](https://github.com/keksgauner/minecraft-cyberente-mod/releases)
[![Java](https://img.shields.io/badge/Java-25+-orange?style=for-the-badge&logo=openjdk)](https://jdk.java.net/25/)
[![License](https://img.shields.io/github/license/keksgauner/minecraft-cyberente-mod?style=for-the-badge)](https://github.com/keksgauner/minecraft-cyberente-mod/blob/master/LICENSE)

> 🛠️ Eine **Minecraft Fabric-Mod** für den privaten CyberEnte-Server.

**Stand:** Grundgerüst. Die Funktionen des Servers (Autos, Homes, Flaggen …) stecken im
[Paper-Plugin](https://github.com/keksgauner/minecraft-cyberente), nicht in dieser Mod.

---

## 📦 Funktionen

- 👋 Begrüßt Spieler beim Betreten des Servers
- ℹ️ `/cyberente` zeigt die installierte Version

---

## ✅ Voraussetzungen

- ☕ **Java 25** oder neuer
- 🧵 **Ein Fabric-Server** für Minecraft 26.2 (auf Paper läuft die Mod nicht)
- 🔌 **[Fabric API](https://modrinth.com/mod/fabric-api)**

Spieler müssen nichts installieren.

---

## 📥 Installation

1. Lade die neueste Version von der [**Releases-Seite**](https://github.com/keksgauner/minecraft-cyberente-mod/releases) herunter.
2. Kopiere die `CyberEnte-fabric.jar` und die Fabric API in den `mods`-Ordner deines Servers.
3. Starte den Server neu.

---

## 🧪 Kompilieren aus dem Quellcode

```bash
git clone https://github.com/keksgauner/minecraft-cyberente-mod.git
cd minecraft-cyberente-mod
./gradlew build
```

Die fertige Mod liegt danach in `build/libs/CyberEnte-fabric.jar`. Der Build formatiert den Code und führt die Tests aus.

| Ordner in `src/main/java/de/datenente/cyberente` | Inhalt |
|---|---|
| `CyberEnte.java` | Start der Mod, verbindet die Funktionen mit Fabric |
| `info/` | Befehl `/cyberente` |
| `welcome/` | Begrüßung |

---

## 🚀 Neue Version veröffentlichen

`version` in `gradle.properties` erhöhen und nach `master` bringen. GitHub baut die Mod dann selbst, setzt den Tag
`v<Version>` und erstellt das Release. Versionen mit Zusatz (`1.0-SNAPSHOT`) werden Vorabversionen.

---

## 👥 Autoren

- 🐤 [@CyberEnte](https://www.github.com/cyberente)
- 🍪 [@KeksGauner](https://www.github.com/keksgauner)
