# Updates der Mod

![Das Fenster mit einer neuen Version](../images/update.png)

Beim Start fragt die Mod im Hintergrund GitHub, ob es eine neuere Version für dein Minecraft gibt. Ohne Internet passiert nichts. Übertragen wird nur, dass
die Mod fragt, nichts über dich. Gibt es eine, öffnet sich auf dem Titelbild ein Fenster:

| Knopf | Wirkung |
|---|---|
| **Jetzt aktualisieren** | lädt und prüft die neue Version |
| **Immer automatisch** | diese und alle späteren, ohne zu fragen; du siehst nur einen kurzen Hinweis |
| **Später** | fragt beim nächsten Start wieder |
| **Diese Version überspringen** | fragt erst bei der nächsten wieder |

Vorher wird nichts heruntergeladen. Die neue Version ist **nach dem nächsten Start** aktiv.

**Ändern:** in [Mod Menu](https://modrinth.com/mod/modmenu) über die Einstellungen der Mod, oder in `config/cyberente.json` bei `updates`: `ask` (fragen), `automatic` (immer automatisch) oder `off`
(nicht nach Updates suchen).

Auf einem Fabric-Server aktualisiert sich die Mod nicht selbst.

## 🔐 Was geprüft wird

Installiert wird nur, wenn alles stimmt. Sonst bleibt die alte Version, und das Fenster nennt den Grund.

- Signatur von CyberEnte über Repo, Version und Prüfsummen, mit demselben Schlüssel wie beim Updater des Servers
- Prüfsumme der Datei
- Die Datei ist diese Mod, in der versprochenen, neueren Version, und passt zu Minecraft, Fabric und Java
- Nur HTTPS und nur GitHub, auch nach Weiterleitungen; höchstens 32 MB und drei Minuten

## 🔁 Wie die Datei getauscht wird

Windows sperrt die Datei, solange das Spiel läuft, und auch sonst lädt das Spiel noch Teile daraus. Zwei Versionen nebeneinander soll es auch nicht geben.
Deshalb wartet die neue im Ordner `mods/.cyberente-update`, den Fabric nicht beachtet, und wird erst **nach dem Spiel** eingesetzt:

1. Sie ersetzt die alte Datei in einem einzigen Schritt, zuerst unter deren Namen.
2. Danach bekommt sie ihren eigenen Namen. Hast du die Datei umbenannt, bleibt dein Name.

So liegt immer genau eine Version im Ordner, auch wenn der Computer mittendrin ausgeht. Im schlimmsten Fall heißt die neue noch wie die alte.

| System | Wer tauscht | Nach einem Absturz des Spiels |
|---|---|---|
| Windows | ein kleines Programm mit dem Java des Spiels, das auf dessen Ende wartet | tauscht es genauso |
| macOS, Linux | das Spiel selbst als letzten Schritt | beim Ende des nächsten Spiels |

Klappt es nicht, weil zum Beispiel der Computer ausging, versucht es die Mod beim nächsten Mal wieder.

Liegt die Mod nicht als normale Datei im `mods`-Ordner (manche Launcher, Entwicklungsumgebung), ersetzt sie nichts. Das Fenster führt dann nur zum Download.
