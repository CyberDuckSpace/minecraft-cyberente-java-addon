#!/usr/bin/env python3
"""
Kopiert die Automodelle des Resource-Packs in die Mod, für Spieler ohne Pack. Mit Pack gewinnt das Pack.

Aufruf aus dem Repo-Hauptordner, nach jeder Änderung der Autos im Pack:
``python3 scripts/copy_car_assets.py <Ordner des Resource-Packs>``. Nur Standardbibliothek.
"""

import json
import shutil
import sys
from pathlib import Path

NAMESPACE = "cyberente"
ASSETS = Path(__file__).resolve().parent.parent / "src/main/resources/assets"
TARGET = ASSETS / NAMESPACE
# Der Turm des Panzerwagens: Luft, die mit custom_model_data zu einem Teil des Turms wird
TURRETS = "minecraft/items/air.json"
FOLDERS = ("models/item/car", "textures/item/car")


def references(value, key: str):
    """Alle Texte unter ``key``, egal wie tief."""
    if isinstance(value, dict):
        for name, child in value.items():
            if name == key and isinstance(child, str):
                yield child
            yield from references(child, key)
    elif isinstance(value, list):
        for child in value:
            yield from references(child, key)


def path_of(identifier: str) -> str:
    namespace, _, path = identifier.partition(":")
    if namespace != NAMESPACE:
        raise ValueError(f"Nicht aus dem Pack: {identifier}")
    return path


def models_in(item: dict) -> list:
    """Die Modelle des Packs in einem Item; die von Minecraft hat jeder."""
    return [path_of(model) for model in references(item, "model") if not model.startswith("minecraft:")]


def copy_json(source: Path, name: str, root: Path = TARGET) -> dict:
    data = json.loads((source / name).read_text(encoding="utf-8"))
    target = root / name
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(json.dumps(data, separators=(",", ":"), ensure_ascii=False) + "\n", encoding="utf-8")
    return data


def main() -> None:
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    source = Path(sys.argv[1]) / "java/assets" / NAMESPACE
    items = sorted((source / "items").glob("car_*.json"))
    if not items:
        sys.exit(f"Keine Autos in {source}")
    for folder in FOLDERS:
        shutil.rmtree(TARGET / folder, ignore_errors=True)
    # Daneben liegen die Schiffe
    for old in (TARGET / "items").glob("car_*.json"):
        old.unlink()

    models, textures = [], set()
    for item in items:
        models += models_in(copy_json(source, f"items/{item.name}"))
    models += models_in(copy_json(source.parent, TURRETS, ASSETS))
    seen = set()
    while models:
        model = models.pop()
        if model in seen:
            continue
        seen.add(model)
        data = copy_json(source, f"models/{model}.json")
        models += map(path_of, references(data, "parent"))
        textures |= {path_of(texture) for texture in data.get("textures", {}).values() if not texture.startswith("#")}
    for texture in sorted(textures):
        target = TARGET / f"textures/{texture}.png"
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(source / f"textures/{texture}.png", target)
    print(f"{len(items)} Autos, {len(seen)} Modelle, {len(textures)} Texturen")


if __name__ == "__main__":
    main()
