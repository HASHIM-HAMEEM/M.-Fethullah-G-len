#!/usr/bin/env python3
"""
Normalize & compress high-resolution monochrome copperplate book covers into
ultra-lightweight, razor-sharp 480x720 WebP assets for Android (app/src/main/assets/covers/).
"""
from __future__ import annotations

import glob
import os
import subprocess
from pathlib import Path

import numpy as np
from PIL import Image, ImageFilter, ImageOps

ROOT = Path(__file__).resolve().parent.parent
SRC_DIR = Path(os.environ.get("COVERS_SRC_DIR", str(ROOT / "raw_covers")))
OUT_DIR = ROOT / "app" / "src" / "main" / "assets" / "covers"
OUT_DIR.mkdir(parents=True, exist_ok=True)

TARGET_W, TARGET_H = 480, 720
PAPER_RGB = np.array([250.0, 249.0, 246.0], dtype=np.float32)  # #FAF9F6 warm editorial ivory
INK_RGB = np.array([22.0, 22.0, 25.0], dtype=np.float32)       # #161619 rich copperplate ink


def normalize_copperplate(img: Image.Image) -> Image.Image:
    """
    Convert to crisp monochrome copperplate etching on uniform #FAF9F6 warm ivory paper,
    centered in exact 2:3 portrait framing with subtle sharpening after Lanczos downsample.
    """
    gray = ImageOps.grayscale(img)
    w, h = gray.size
    target_ratio = TARGET_W / TARGET_H
    cur_ratio = w / h

    # Center-crop gently if aspect ratio differs slightly from 2:3
    if abs(cur_ratio - target_ratio) > 0.015:
        if cur_ratio > target_ratio:
            new_w = int(round(h * target_ratio))
            x0 = (w - new_w) // 2
            gray = gray.crop((x0, 0, x0 + new_w, h))
        else:
            new_h = int(round(w / target_ratio))
            y0 = (h - new_h) // 2
            gray = gray.crop((0, y0, w, y0 + new_h))

    gray = gray.resize((TARGET_W, TARGET_H), Image.Resampling.LANCZOS)
    # Gentle unsharp mask to keep delicate engraving linework razor sharp
    gray = gray.filter(ImageFilter.UnsharpMask(radius=0.8, percent=55, threshold=2))

    arr = np.asarray(gray, dtype=np.float32)
    # Auto-clamp near-white paper noise (>= 244) cleanly to pure 1.0 paper so edges blend seamlessly
    hi = max(240.0, float(np.percentile(arr, 96)))
    lo = min(20.0, float(np.percentile(arr, 1)))
    t = np.clip((arr - lo) / max(1.0, (hi - lo)), 0.0, 1.0)
    # Smoothly snap very light background (>0.96) to pure paper (1.0) for ultra-clean WebP compression
    t = np.where(t > 0.955, 1.0, t)

    rgb = INK_RGB[None, None, :] * (1.0 - t[:, :, None]) + PAPER_RGB[None, None, :] * t[:, :, None]
    return Image.fromarray(np.clip(rgb, 0, 255).astype(np.uint8), mode="RGB")


def save_webp(img: Image.Image, out_webp: Path, quality: int = 80) -> int:
    tmp_png = out_webp.with_suffix(".tmp.png")
    img.save(tmp_png, format="PNG")
    try:
        subprocess.run(
            [
                "/opt/homebrew/bin/cwebp",
                "-quiet",
                "-q", str(quality),
                "-m", "6",
                "-sharp_yuv",
                "-af",
                str(tmp_png),
                "-o", str(out_webp),
            ],
            check=True,
        )
    finally:
        if tmp_png.exists():
            tmp_png.unlink()
    return out_webp.stat().st_size


def process_ai_covers() -> dict[str, int]:
    results: dict[str, int] = {}
    for jpg_path in sorted(SRC_DIR.glob("*_[0-9]*.jpg")):
        stem = jpg_path.stem
        # Strip trailing timestamp _17960...
        slug = "_".join(stem.split("_")[:-1])
        img = Image.open(jpg_path)
        norm = normalize_copperplate(img)
        out_webp = OUT_DIR / f"{slug}.webp"
        sz = save_webp(norm, out_webp, quality=80)
        results[slug] = sz
        print(f"  [AI]   {slug:28s} -> {out_webp.name} ({sz / 1024:5.1f} KB)")
    return results


if __name__ == "__main__":
    res = process_ai_covers()
    total_kb = sum(res.values()) / 1024.0
    print(f"Compressed {len(res)} AI covers -> {total_kb:.1f} KB total (avg {total_kb / max(1, len(res)):.1f} KB/cover)")
