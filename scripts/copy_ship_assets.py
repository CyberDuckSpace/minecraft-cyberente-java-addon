#!/usr/bin/env python3
"""
Kopiert die Raumschiffe in die Mod: die Modelle aus dem Resource-Pack und die Formen aus dem Space-Plugin
(``ships.json``: daran erkennt die Mod ein Schiff aus Blöcken, dort stehen auch Düsen und Lichter).

Aufruf aus dem Repo-Hauptordner, nach jeder Änderung der Schiffe:
``python3 scripts/copy_ship_assets.py <Ordner des Resource-Packs> <Ordner von Space>``. Nur Standardbibliothek.
"""

import json
import shutil
import sys
from pathlib import Path

from copy_car_assets import NAMESPACE, TARGET, copy_json, path_of, references

SHIPS = TARGET.parent / "cyberente_addon/ships.json"
# Blöcke pro Tick bei voller Fahrt, wie ShipKind und ShipFlight im Plugin
SPEEDS = {"ufo": 0.9, "ship_scout": 1.62, "ship_rescue": 0.81, "ship_freighter": 0.54, "ship_fighter": 1.17}
FLAMES = {"light_blue_concrete": "#59BFFF", "orange_concrete": "#FF8426"}
# Bis Space 0.2.9 hat das UFO keinen Strich im Cockpit: die ersten drei Teile fehlen
OLD_UFO_SKIPS = 3
# Kantenlängen einer Lampe in Pixeln; dünner oder größer sind leuchtende Striche und Flächen
LAMP = (0.5, 2.01)


def copy_models(source: Path) -> None:
    items = sorted([*(source / "items").glob("ship_*.json"), *(source / "items").glob("ufo*.json")])
    if not items:
        sys.exit(f"Keine Raumschiffe in {source}")
    for old in [*(TARGET / "items").glob("ship_*.json"), *(TARGET / "items").glob("ufo*.json")]:
        old.unlink()
    models = {path_of(name) for item in items for name in references(copy_json(source, f"items/{item.name}"), "model")}
    for model in sorted(models):
        for texture in {path_of(name) for name in copy_json(source, f"models/{model}.json")["textures"].values() if name[0] != "#"}:
            target = TARGET / f"textures/{texture}.png"
            target.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(source / f"textures/{texture}.png", target)
    print(f"{len(items)} Items, {len(models)} Modelle")


def lamps(source: Path, model: str) -> list:
    """Die Mitte jeder Lampe in Blöcken: +X links, +Z vorne, Y ab dem Boden."""
    data = json.loads((source / f"models/item/{model}.json").read_text(encoding="utf-8"))
    scale = data["display"]["fixed"]["scale"][0] / 16
    found = []
    for element in data["elements"]:
        low, high = element["from"], element["to"]
        if not element.get("light_emission") or not all(LAMP[0] <= b - a <= LAMP[1] for a, b in zip(low, high)):
            continue
        x, y, z = ((a + b) / 2 - 8 for a, b in zip(low, high))
        found.append([round(value, 3) + 0.0 for value in (-x * scale, y * scale + 1, -z * scale)])
    return found


def box(part: dict) -> dict:
    return {"block": part["block"], "size": part["size"]}


def ship(kind: str, model: dict, source: Path) -> dict:
    hull, ring = ([box(part) for part in model[name]] for name in ("hull", "ring"))
    shapes = [{"hull": hull, "ring": ring}]
    if kind == "ufo":
        shapes.append({"hull": hull[OLD_UFO_SKIPS:], "ring": ring})
    nozzles = [part for part in model["hull"] if model["engines"] and part.get("light") and part["block"] in FLAMES]
    return {
        "id": kind,
        "speed": SPEEDS[kind],
        "engines": model["engines"],
        "nozzle": nozzles[0]["size"][0] if nozzles else 0,
        "flame": FLAMES[nozzles[0]["block"]] if nozzles else None,
        "lamps": lamps(source, "ufo") if kind == "ufo" else [],
        "ringLamps": lamps(source, "ufo_ring") if kind == "ufo" else [],
        "shapes": shapes,
    }


def main() -> None:
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    source = Path(sys.argv[1]) / "java/assets" / NAMESPACE
    copy_models(source)
    models = json.loads((Path(sys.argv[2]) / "src/main/resources/storage/ship-models.json").read_text(encoding="utf-8"))
    ships = [ship(kind, model, source) for kind, model in models.items() if kind in SPEEDS]
    SHIPS.write_text(json.dumps(ships, separators=(",", ":")) + "\n", encoding="utf-8")
    print(f"{len(ships)} Formen")


if __name__ == "__main__":
    main()
