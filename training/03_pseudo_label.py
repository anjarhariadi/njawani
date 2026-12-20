#!/usr/bin/env python3
"""Add COCO boxes (person, bottle, cup, ...) to the images in merged/, so the new datasets
don't teach the model that those objects are background. Run after merge_datasets.py with a
COCO SavedModel from the TF2 Detection Model Zoo, e.g. efficientdet_d4_coco17_tpu-32:

    .venv/bin/python pseudo_label.py models/efficientdet_d2_coco17_tpu-32/saved_model [--score 0.5] [--keep manungsa]

The detector only labels training data; the app still runs SSD MobileNet V2 on LiteRT.
Added boxes carry "pseudo": true and a rerun replaces them. Raw detections are cached in
merged/<split>/_detections.json, so trying another --score does not run the model again.
"""
import argparse
import json
from pathlib import Path

HERE = Path(__file__).resolve().parent
MERGED = HERE / "merged"
SPLITS = ["train", "valid", "test"]
COCO_MAX_ID = 90  # zoo models output COCO ids 1..90, the same ids merged/ uses for COCO classes
CACHE_MIN_SCORE = 0.2


def overlap(a, b):
    """IoU of boxes a and b, and the share of a that lies inside b. Boxes are COCO [x, y, w, h]."""
    ix = max(0, min(a[0] + a[2], b[0] + b[2]) - max(a[0], b[0]))
    iy = max(0, min(a[1] + a[3], b[1] + b[3]) - max(a[1], b[1]))
    inter = ix * iy
    return inter / (a[2] * a[3] + b[2] * b[3] - inter), inter / (a[2] * a[3])


def clashes(box, labelled):
    """True when box is the same object as a labelled box (a grocery bottle also seen as COCO 'bottle')."""
    return any(iou >= 0.5 or inside >= 0.8 for iou, inside in (overlap(box, b) for b in labelled))


assert clashes([0, 0, 10, 10], [[1, 1, 10, 10]])              # same object
assert clashes([2, 2, 4, 4], [[0, 0, 10, 10]])                # inside a labelled product
assert not clashes([0, 0, 100, 100], [[10, 10, 10, 10]])      # a table under a product stays
assert not clashes([0, 0, 10, 10], [[50, 50, 10, 10]])


def detect_split(load_model, split_dir, images):
    import tensorflow as tf
    cache_file = split_dir / "_detections.json"
    cache = json.loads(cache_file.read_text()) if cache_file.exists() else {}
    todo = [img for img in images if img["file_name"] not in cache]
    model = load_model() if todo else None
    for n, img in enumerate(todo, 1):
        pixels = tf.io.decode_image(tf.io.read_file(str(split_dir / img["file_name"])), channels=3)
        out = model(pixels[tf.newaxis])
        w, h = img["width"], img["height"]
        dets = []
        for (y0, x0, y1, x1), c, s in zip(out["detection_boxes"][0].numpy(),
                                          out["detection_classes"][0].numpy(),
                                          out["detection_scores"][0].numpy()):
            if s >= CACHE_MIN_SCORE:
                dets.append({"category_id": int(c), "score": round(float(s), 4),
                             "bbox": [round(float(x0 * w), 1), round(float(y0 * h), 1),
                                      round(float((x1 - x0) * w), 1), round(float((y1 - y0) * h), 1)]})
        cache[img["file_name"]] = dets
        if n % 50 == 0 or n == len(todo):
            cache_file.write_text(json.dumps(cache))  # checkpoint: a killed run resumes here
            print(f"  {split_dir.name}: {n}/{len(todo)}", flush=True)
    return cache


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("saved_model", help="COCO detector SavedModel directory")
    parser.add_argument("--score", type=float, default=0.5, help="minimum score for an added box")
    # Checked on the grocery images (2026-12-20): person boxes (hands holding products) were right; the rest were
    # mostly wrong at every score: cans as "bottle", whole shelves as "refrigerator", boxes as "book".
    parser.add_argument("--keep", default="manungsa", help="comma-separated class names (labels.csv latin) to add")
    args = parser.parse_args()
    if args.score < CACHE_MIN_SCORE:
        parser.error(f"--score below {CACHE_MIN_SCORE} needs a lower CACHE_MIN_SCORE and a fresh cache")

    model = []  # loaded on first need: a fully cached rerun skips TensorFlow's slow start

    def load_model():
        if not model:
            import tensorflow as tf
            model.append(tf.saved_model.load(args.saved_model))
        return model[0]

    for split in SPLITS:
        split_dir = MERGED / split
        data = json.loads((split_dir / "_annotations.coco.json").read_text(encoding="utf-8"))
        names = {c["id"]: c["name"] for c in data["categories"]}
        keep = {i for i, n in names.items() if n in args.keep.split(",")}
        if len(keep) != len(args.keep.split(",")):
            parser.error(f"--keep names must be class names from label_map.pbtxt, got {args.keep}")
        data["annotations"] = [a for a in data["annotations"] if not a.get("pseudo")]
        dets = detect_split(load_model, split_dir, data["images"])

        labelled = {}
        for a in data["annotations"]:
            labelled.setdefault(a["image_id"], []).append(a["bbox"])
        next_id = max((a["id"] for a in data["annotations"]), default=0) + 1
        added = {}
        for img in data["images"]:
            for d in dets[img["file_name"]]:
                c, box = d["category_id"], d["bbox"]
                if d["score"] < args.score or c not in keep or not 1 <= c <= COCO_MAX_ID or box[2] < 1 or box[3] < 1:
                    continue
                if clashes(box, labelled.get(img["id"], [])):
                    continue
                data["annotations"].append({"id": next_id, "image_id": img["id"], "category_id": c,
                                            "bbox": box, "area": box[2] * box[3], "iscrowd": 0,
                                            "pseudo": True})
                next_id += 1
                added[names[c]] = added.get(names[c], 0) + 1
        (split_dir / "_annotations.coco.json").write_text(json.dumps(data, ensure_ascii=False), encoding="utf-8")
        print(f"{split}: added {sum(added.values())} pseudo boxes: "
              + ", ".join(f"{n} {k}" for n, k in sorted(added.items(), key=lambda x: -x[1])))


if __name__ == "__main__":
    main()
