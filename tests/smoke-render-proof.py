#!/usr/bin/env python3
"""Compare reproducible Mesa GLES captures, not delivery Android screenshots."""
import csv
import sys
from pathlib import Path
from PIL import Image, ImageChops, ImageDraw, ImageFont

SAMPLES = ("inside", "behind", "body-only", "flash-only", "tip-peeking", "front", "side")
old, new, out = map(Path, sys.argv[1:4])
out.mkdir(parents=True, exist_ok=True)

def frame(root, quality, which):
    return Image.open(root / f"smoke-p{quality}-{which}.png").convert("RGB")

def changed(a, b):
    r, g, bl = ImageChops.difference(a, b).split()
    return a.width * a.height - ImageChops.lighter(ImageChops.lighter(r, g), bl).histogram()[0]

rows = []
for quality in range(5):
    control_before = frame(old, quality, "control")
    control_after = frame(new, quality, "control")
    for case in SAMPLES:
        a = changed(control_before, frame(old, quality, case))
        b = changed(control_after, frame(new, quality, case))
        rows.append((quality, control_after.width, control_after.height, case, a, b))
        if case in ("inside", "behind", "body-only", "flash-only", "tip-peeking"):
            assert b == 0, (quality, case, b)
            if case == "inside":
                assert a >= 80, (quality, case, a)
        else:
            assert min(a, b) >= 70, (quality, case, a, b)

with (out / "smoke-matrix.csv").open("w", newline="") as f:
    writer = csv.writer(f)
    writer.writerow(("preset", "width", "height", "case", "changed_pixels_070", "changed_pixels_fixed"))
    writer.writerows(rows)

def font(size, bold=False):
    f = ("DejaVuSans-Bold.ttf" if bold else "DejaVuSans.ttf")
    try:
        return ImageFont.truetype(f, size)
    except OSError:
        return ImageFont.load_default(size=size)

stage = Image.new("RGB", (1480, 900), "#12212a")
d = ImageDraw.Draw(stage)
d.text((20, 17), "Туман: фигура внутри больше не просвечивает", fill="#eef5f2", font=font(31, True))
d.text((21, 61), "Одинаковая камера и сцена · производственный GLES на хосте, не снимок телефона", fill="#adc4c8", font=font(17))
for row, case in enumerate(("inside", "front")):
    y = 93 + 397*row
    for col, (root, label) in enumerate(((old, "0.7.0"), (new, "Исправлено"))):
        x = 20 + 733*col
        detail = "фигура внутри" if row == 0 else "фигура перед облаком видна"
        d.text((x, y), f"{label} · {detail}", fill="#d2e8e4", font=font(17, True))
        img = frame(root, 3, case)
        img.thumbnail((713, 370), Image.Resampling.LANCZOS)
        stage.paste(img, (x, y+24))
stage.save(out / "Frontgrid-Smoke-Comparison.png", optimize=True)

print("PASS: mature cloud produces zero pixels from covered fighters, shadows or flashes on all five presets; front and side remain visible.")
