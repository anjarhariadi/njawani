#!/usr/bin/env python3
"""Merge the Roboflow COCO exports in additional_dataset/ into one dataset whose new
classes come after the 90 COCO classes, so the app's labels.csv only gains rows.

    python3 training/merge_datasets.py

Reads  additional_dataset/<Name>.v<N>i.coco/{train,valid,test}/_annotations.coco.json
       new_classes.csv (app id, dataset, source class name -> new name)
Writes merged/{train,valid,test}/ (images + _annotations.coco.json) and merged/label_map.pbtxt.
Ids in the output are 1-based like COCO and the TF OD API label map: app id n -> id n + 1.
"""
import csv
import json
import re
import shutil
import sys
from collections import Counter
from pathlib import Path

HERE = Path(__file__).resolve().parent
SOURCE = HERE / "additional_dataset"
OUT = HERE / "merged"
APP_LABELS = HERE.parent / "mobile/app/src/main/assets/labels.csv"
SPLITS = ["train", "valid", "test"]  # train first: valid/test drop images that also appear in train
# Stock-photo sites own these images whatever the dataset page says, and they are often watermarked.
STOCK = re.compile(r"istock|shutterstock|getty|dreamstime|alamy|123rf|depositphotos|adobestock", re.I)


def source_stem(file_name):
    """Roboflow names exports <original>_<ext>.rf.<hash>.jpg; augmented copies share the original."""
    return re.sub(r"\.rf\..*$", "", file_name)


def read_csv(path):
    with open(path, encoding="utf-8", newline="") as f:
        return list(csv.DictReader(f))


def main():
    app = read_csv(APP_LABELS)
    classes = read_csv(HERE / "new_classes.csv")
    if [int(r["id"]) for r in app] != list(range(len(app))):
        sys.exit(f"{APP_LABELS}: ids are not 0..{len(app) - 1} in order")
    new_ids = sorted({int(r["id"]) for r in classes})
    if new_ids != list(range(len(app), len(app) + len(new_ids))):
        sys.exit(f"new_classes.csv: ids must continue labels.csv from {len(app)} without gaps")

    to_id = {(r["dataset"], r["source"]): int(r["id"]) + 1 for r in classes}
    names = {int(r["id"]) + 1: r["latin"] for r in app if r["latin"] != "???"}
    names |= {int(r["id"]) + 1: r["latin"] for r in classes}

    datasets = sorted(SOURCE.glob("*.coco"))
    if not datasets:
        sys.exit(f"no *.coco folders in {SOURCE}")
    if OUT.exists():
        shutil.rmtree(OUT)

    train_stems = set()
    for split in SPLITS:
        out_dir = OUT / split
        out_dir.mkdir(parents=True)
        images, annotations = [], []
        dropped = Counter()
        for ds in datasets:
            name = ds.name.split(".")[0]  # Indonesia-Grocery.v1i.coco -> Indonesia-Grocery
            src = json.loads((ds / split / "_annotations.coco.json").read_text(encoding="utf-8"))
            cats = {c["id"]: c["name"] for c in src["categories"]}
            boxes = {}
            for a in src["annotations"]:
                boxes.setdefault(a["image_id"], []).append(a)
            for img in src["images"]:
                stem = (name, source_stem(img["file_name"]))
                if STOCK.search(img["file_name"]):
                    dropped["stock photo"] += 1
                    continue
                if split == "train":
                    train_stems.add(stem)
                elif stem in train_stems:
                    dropped["also in train"] += 1
                    continue
                new_image_id = len(images) + 1
                file_name = f"{name}__{img['file_name']}"
                shutil.copy2(ds / split / img["file_name"], out_dir / file_name)
                images.append({"id": new_image_id, "file_name": file_name,
                               "width": img["width"], "height": img["height"]})
                for a in boxes.get(img["id"], []):
                    x, y, w, h = a["bbox"]
                    if w < 1 or h < 1:
                        dropped["degenerate box"] += 1
                        continue
                    key = (name, cats[a["category_id"]])
                    if key not in to_id:
                        sys.exit(f"{ds.name}/{split}: class {key[1]!r} is not in new_classes.csv")
                    annotations.append({"id": len(annotations) + 1, "image_id": new_image_id,
                                        "category_id": to_id[key], "bbox": [x, y, w, h],
                                        "area": w * h, "iscrowd": 0})
        categories = [{"id": i, "name": n, "supercategory": "none"} for i, n in sorted(names.items())]
        (out_dir / "_annotations.coco.json").write_text(
            json.dumps({"images": images, "annotations": annotations, "categories": categories},
                       ensure_ascii=False), encoding="utf-8")
        per_class = Counter(names[a["category_id"]] for a in annotations)
        print(f"{split}: {len(images)} images, {len(annotations)} boxes, dropped {dict(dropped) or 'nothing'}")
        print("  " + ", ".join(f"{n} {c}" for n, c in sorted(per_class.items(), key=lambda x: -x[1])))

    with open(OUT / "label_map.pbtxt", "w", encoding="utf-8") as f:
        for i, n in sorted(names.items()):
            f.write(f"item {{\n  id: {i}\n  name: {json.dumps(n, ensure_ascii=False)}\n}}\n")
    print(f"wrote {OUT}")


if __name__ == "__main__":
    main()
