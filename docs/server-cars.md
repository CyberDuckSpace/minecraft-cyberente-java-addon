# 🛞 Autos des CyberEnte-Servers

Auf dem CyberEnte-Server (Paper) sind Autos Items, die man hinstellt. Mit der Mod sehen sie lebendiger aus:

- Die Räder drehen sich mit dem gefahrenen Weg, die Vorderräder lenken in die Kurve.
- Das Auto nickt etwas beim Gasgeben und Bremsen und neigt sich in Kurven.
- Im Dunkeln gehen mit Fahrer die Scheinwerfer und Rücklichter an, beim Bremsen die Bremslichter. Der Schein auf der Straße ist nur
  gezeichnet: Blöcke werden nicht heller, und am Hang verschwindet er teilweise im Boden.
- Das Lenkrad dreht sich mit. Aus dem Auspuff kommen Wolken, beim Gasgeben mehr. Der Rover fährt elektrisch.
- Boote haben keine Räder und keinen Auspuff, alles andere schon.
- Die Modelle sind in der Mod. Man sieht sie auch ohne Resource-Pack; mit Pack gelten die Modelle des Packs. Im Inventar
  zeigt nur das Pack das Auto, sonst eine Lore.

Es reicht, wenn der Spieler die Mod hat. Fahren und Schaden macht weiter der Server.

## So funktioniert es

Code: `src/client/java/de/datenente/cyberente/client/servercars`

1. **Melden** (`ServerCars`): Die Mod registriert den Kanal `cyberente:cars`. Darüber wird nichts geschickt; der Server
   sieht nur, dass es die Mod gibt. Der Kanal `cyberente:mod/<Version>` nennt ihm die Version (`VersionPayload`), so kann er
   auf eine neuere hinweisen.
2. **Erkennen** (`CarNames`): Ein Auto ist ein Item-Display mit einem Item-Modell `cyberente:car_…`.
3. **Zerlegen** (`CarParts`): Beim Laden sucht die Mod im Modell vier Reifen (Textur `cyberente:item/car/tire`) und nimmt
   alles, was in ihnen liegt, als Rad. Neue Autos im Pack gehen damit von selbst.
   Lenkrad, Lampen und Auspuff findet sie genauso an Form und Textur (`CarDetails`).
4. **Bewegen** (`CarMotion`): Weg und Drehung pro Tick ergeben Räder, Lenkung und Neigung. Ab etwa 19 km/h drehen die
   Räder nicht mehr schneller, sonst sähe es aus, als stünden sie.
5. **Lichter und Auspuff** (`CarLights`, `CarExhaust`): Hell oder dunkel sagt das Licht am Ort des Autos, also auch im Tunnel.
   Bremsen erkennt die Mod daran, dass das Auto schneller langsamer wird als beim Rollen.

Das Maul des Kampfautos zeichnet die Mod genau so, wie es das Pack für die Zahl im Item vorgibt. Den Turm des Panzerwagens dreht der Server als
eigene Item-Displays (`minecraft:air` mit dem Namen des Teils, `java/assets/minecraft/items/air.json` im Pack); mit so einem Turm neigt sich das Auto nicht, sonst
stünde er schief darauf. Kennt die Mod den Aufbau
eines Modells nicht, bleibt das Auto so, wie das Pack es zeigt.

## Weichere Bewegung

Code: `src/client/java/de/datenente/cyberente/client/seats`

Der Server schickt den Platz eines Fahrzeugs nur alle drei Ticks, und die Pakete kommen mal früher, mal später. `SeatPath` gleicht das
aus: eigene Uhr, kurz weiterfahren, wenn ein Paket fehlt, Ecken abrunden. Das gilt für das unsichtbare Schwein, auf dem Fahrzeug
und Fahrer sitzen, und für die Sitze daneben. Das Bild hängt dadurch etwa einen Tick mehr zurück. An den Server geht nichts davon.

## Modelle auffrischen

Nach Änderungen an den Autos im Resource-Pack:

```bash
python3 scripts/copy_car_assets.py <Ordner des Resource-Packs>
```
