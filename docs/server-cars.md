# 🛞 Autos des CyberEnte-Servers

Auf dem CyberEnte-Server (Paper) sind Autos Items, die man hinstellt. Mit der Mod sehen sie lebendiger aus:

- Die Räder drehen sich mit dem gefahrenen Weg, die Vorderräder lenken in die Kurve.
- Das Auto nickt etwas beim Gasgeben und Bremsen und neigt sich in Kurven.
- Boote haben keine Räder, sie neigen sich nur.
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
4. **Bewegen** (`CarMotion`): Weg und Drehung pro Tick ergeben Räder, Lenkung und Neigung. Ab etwa 19 km/h drehen die
   Räder nicht mehr schneller, sonst sähe es aus, als stünden sie.

Das Maul des Kampfautos zeichnet die Mod genau so, wie es das Pack für die Zahl im Item vorgibt. Kennt die Mod den Aufbau
eines Modells nicht, bleibt das Auto so, wie das Pack es zeigt.

## Modelle auffrischen

Nach Änderungen an den Autos im Resource-Pack:

```bash
python3 scripts/copy_car_assets.py <Ordner des Resource-Packs>
```
