# 🎒 Items des CyberEnte-Servers

Auf dem CyberEnte-Server hat das Kreativinventar den Reiter **CyberEnte-Server** mit allem, was es auch über
`/item cyberente:<item>` gibt: UFO, Fahrzeuge, Werkzeuge, Rezepte. Man nimmt die Items heraus wie alle anderen.

Den Reiter sieht, wer `/item` benutzen darf. In eigenen Welten und auf anderen Servern gibt es ihn nicht. Der Reiter
„CyberEnte-Autos“ enthält die Autos der Mod. Ihn gibt es nur in eigenen Welten und auf Servern, auf denen die Mod
selbst läuft (Kanal `cyberente_addon:mod`): Andere Server trennen sonst die Verbindung.

## So funktioniert es

Code: `src/client/java/de/datenente/cyberente/client/serveritems`

1. **Melden:** Die Mod registriert den Kanal `cyberente:items`.
2. **Liste:** Der Server schickt darüber alle Items, deren Funktion an ist, und noch einmal, sobald sein Resource Pack geladen ist, denn dann
   sehen manche anders aus (Raumanzug): Anzahl, dann je Item Länge und
   komprimiertes NBT (`ServerItemsPayload`).
3. **Zeigen:** `ServerItems` füllt damit den Reiter. Ein Item, das die Mod nicht lesen kann, fehlt und steht im Log.

Neue Items des Servers brauchen deshalb keine neue Mod.
