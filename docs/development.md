# Entwickeln

| Ordner in `src/main/java/de/datenente/cyberente` | Inhalt |
|---|---|
| `CyberEnte.java` | Start der Mod, verbindet die Funktionen mit Fabric |
| `start/` | Fehlt die Fabric API, zeigt ein Fenster, was zu tun ist, und das Spiel endet. Sie steht deshalb nur unter `recommends`, sonst käme das Fenster von Fabric |
| `cars/` | Die Autos (`Car`, `BattleCar`, `ColoredCar`, Modelle in `CarModel`): Fahren (`CarPhysics`), Schaden (`CarRam`, `RamDamage`), Animationen (`StrikeAnimation`, `WheelAnimation`), Item und Registrierung |
| `info/` | Befehl `/cyberentemod` |
| `welcome/` | Begrüßung |

Die Darstellung liegt in `src/client`, dort auch die [Autos](server-cars.md) (`servercars/`) und [Raumschiffe](server-ships.md)
(`serverships/`) des Servers, ihre weichere Bewegung (`seats/`) und die Lichter (`lights/`),
dazu die [Menüs](server-menus.md) (`menus/`) und [Items](server-items.md) (`serveritems/`) des Servers, die Tests in `src/test` und `src/gametest`.

## 🚀 Neue Version veröffentlichen

`version` in `gradle.properties` erhöhen und nach `master` bringen. GitHub baut die Mod dann selbst, setzt den Tag
`v<Version>` und erstellt das Release. Versionen mit Zusatz (`1.0-SNAPSHOT`) werden Vorabversionen.
