# 🛸 Raumschiffe des CyberEnte-Servers

Auf dem CyberEnte-Server (Paper) fliegen das UFO und vier Raumschiffe. Mit der Mod sehen sie lebendiger aus:

- **UFO:** Die Lampen leuchten und pulsieren, unter ihm liegt ein grüner Schein. Die Unterseite dreht sich auch, wenn es steht.
- **Erkunder, Rettungsschiff, Frachter, Kampfschiff:** Aus den Triebwerken kommt Feuer, je schneller, desto länger. Beim Schweben
  bleibt eine kleine Flamme, ohne Pilot ist es aus.
- **Ohne Resource-Pack:** Statt der Blöcke sieht man die Modelle des Packs, sie sind in der Mod. Mit Pack gelten die des Packs.
- **Weicher:** Fahrzeuge und Kamera bewegen sich gleichmäßiger, siehe [Autos](server-cars.md#weichere-bewegung).

Es reicht, wenn der Spieler die Mod hat. Fliegen macht weiter der Server, er braucht nichts Neues.

## So funktioniert es

Code: `src/client/java/de/datenente/cyberente/client/serverships`

1. **Erkennen** (`ServerShips`): Mit Pack ist ein Schiff ein Item-Display mit dem Modell `cyberente:ufo…` oder
   `cyberente:ship_…`, die Unterseite des UFOs ist `cyberente:ufo_ring`. Ohne Pack schickt der Server Block-Displays auf
   einem unsichtbaren Schwein: Passen Blöcke, Größen und Reihenfolge zu `ships.json`, ist es ein Schiff. Die Farbe steht im Block.
2. **Zeichnen** (`BlockShipRenderer`): Einer der Blöcke zeichnet den Rumpf, einer die Unterseite, die übrigen nichts.
3. **Feuer und Licht** (`ShipMotion`, `RingMotion`, `ShipLights`): Der Weg pro Tick ergibt Flamme und Helligkeit. Düsen und Lampen
   stehen in `ships.json`.

Kennt die Mod ein Schiff nicht, bleibt es so, wie der Server es zeigt. Das UFO bis Space 0.2.9 (ohne blauen Strich im Cockpit)
kennt sie auch.

## Auffrischen

Nach Änderungen an den Schiffen im Resource-Pack oder in Space:

```bash
python3 scripts/copy_ship_assets.py <Ordner des Resource-Packs> <Ordner von Space>
```

`scripts/light_textures.py` zeichnet die Bilder für Feuer und Licht.
