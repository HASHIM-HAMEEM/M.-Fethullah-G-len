#!/usr/bin/env python3
"""
High-resolution copperplate etching & stipple engraving cover generator for the
remaining 20 books in books/manifest.json, matching the exact #FAF9F6 warm ivory
paper and monochrome black pen-and-ink aesthetic of the 13 AI-generated covers
and the user's reference Cloudinary collection.
"""
from __future__ import annotations

import math
import random
import sys
from pathlib import Path
from typing import List, Tuple

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

SCRIPT_DIR = Path(__file__).resolve().parent
sys.path.insert(0, str(SCRIPT_DIR))
from optimize_covers import OUT_DIR, normalize_copperplate, save_webp  # noqa: E402

# 2x supersampled canvas (960x1440 -> downsampled to 480x720 with LANCZOS)
W, H = 960, 1440
BG = 252
INK = 18


class EtchingCanvas:
    def __init__(self, seed: int):
        self.rng = random.Random(seed)
        self.img = Image.new("L", (W, H), BG)
        self.draw = ImageDraw.Draw(self.img)

    def ink(self, alpha: float = 1.0) -> int:
        alpha = max(0.0, min(1.0, alpha))
        return int(round(BG * (1.0 - alpha) + INK * alpha))

    def wobble_pts(
        self,
        pts: List[Tuple[float, float]],
        amp: float = 0.7,
        step: float = 10.0,
    ) -> List[Tuple[float, float]]:
        out: List[Tuple[float, float]] = []
        for i in range(len(pts) - 1):
            x0, y0 = pts[i]
            x1, y1 = pts[i + 1]
            dist = math.hypot(x1 - x0, y1 - y0)
            n = max(1, int(dist / step))
            for k in range(n):
                t = k / n
                x = x0 + (x1 - x0) * t
                y = y0 + (y1 - y0) * t
                if 0 < k < n and amp > 0:
                    x += self.rng.uniform(-amp, amp)
                    y += self.rng.uniform(-amp, amp)
                out.append((x, y))
        if pts:
            out.append(pts[-1])
        return out

    def line(
        self,
        x0: float,
        y0: float,
        x1: float,
        y1: float,
        width: float = 2.0,
        alpha: float = 0.92,
        wobble: float = 0.45,
    ) -> None:
        pts = self.wobble_pts([(x0, y0), (x1, y1)], amp=wobble, step=14.0)
        self.draw.line(pts, fill=self.ink(alpha), width=max(1, int(round(width))))

    def polyline(
        self,
        pts: List[Tuple[float, float]],
        width: float = 2.0,
        alpha: float = 0.92,
        wobble: float = 0.4,
        closed: bool = False,
    ) -> None:
        p = list(pts)
        if closed and len(p) > 2:
            p.append(p[0])
        wp = self.wobble_pts(p, amp=wobble, step=12.0)
        self.draw.line(wp, fill=self.ink(alpha), width=max(1, int(round(width))))

    def bezier(
        self,
        p0: Tuple[float, float],
        p1: Tuple[float, float],
        p2: Tuple[float, float],
        p3: Tuple[float, float],
        steps: int = 36,
        width: float = 2.0,
        alpha: float = 0.92,
        wobble: float = 0.35,
    ) -> List[Tuple[float, float]]:
        pts = []
        for i in range(steps + 1):
            t = i / steps
            mt = 1.0 - t
            x = (
                mt**3 * p0[0]
                + 3 * mt**2 * t * p1[0]
                + 3 * mt * t**2 * p2[0]
                + t**3 * p3[0]
            )
            y = (
                mt**3 * p0[1]
                + 3 * mt**2 * t * p1[1]
                + 3 * mt * t**2 * p2[1]
                + t**3 * p3[1]
            )
            pts.append((x, y))
        self.polyline(pts, width=width, alpha=alpha, wobble=wobble)
        return pts

    def quad(
        self,
        p0: Tuple[float, float],
        p1: Tuple[float, float],
        p2: Tuple[float, float],
        steps: int = 28,
        width: float = 2.0,
        alpha: float = 0.92,
        wobble: float = 0.35,
    ) -> List[Tuple[float, float]]:
        pts = []
        for i in range(steps + 1):
            t = i / steps
            mt = 1.0 - t
            x = mt**2 * p0[0] + 2 * mt * t * p1[0] + t**2 * p2[0]
            y = mt**2 * p0[1] + 2 * mt * t * p1[1] + t**2 * p2[1]
            pts.append((x, y))
        self.polyline(pts, width=width, alpha=alpha, wobble=wobble)
        return pts

    def circle(
        self,
        cx: float,
        cy: float,
        r: float,
        width: float = 2.0,
        alpha: float = 0.9,
        wobble: float = 0.3,
        segments: int = 96,
        dashed: bool = False,
        dotted: bool = False,
    ) -> None:
        if dotted:
            n = max(16, int(2 * math.pi * r / 11.0))
            for i in range(n):
                a = 2 * math.pi * i / n
                px = cx + r * math.cos(a)
                py = cy + r * math.sin(a)
                self.dot(px, py, radius=max(1.1, width * 0.7), alpha=alpha)
            return
        if dashed:
            n = max(20, int(2 * math.pi * r / 16.0))
            for i in range(0, n, 2):
                a0 = 2 * math.pi * i / n
                a1 = 2 * math.pi * (i + 1) / n
                self.line(
                    cx + r * math.cos(a0),
                    cy + r * math.sin(a0),
                    cx + r * math.cos(a1),
                    cy + r * math.sin(a1),
                    width=width,
                    alpha=alpha,
                    wobble=wobble * 0.5,
                )
            return
        pts = [
            (cx + r * math.cos(2 * math.pi * i / segments), cy + r * math.sin(2 * math.pi * i / segments))
            for i in range(segments + 1)
        ]
        self.polyline(pts, width=width, alpha=alpha, wobble=wobble)

    def ellipse(
        self,
        cx: float,
        cy: float,
        rx: float,
        ry: float,
        rot: float = 0.0,
        width: float = 2.0,
        alpha: float = 0.9,
        wobble: float = 0.25,
        segments: int = 84,
        dotted: bool = False,
    ) -> None:
        cr, sr = math.cos(rot), math.sin(rot)
        if dotted:
            n = max(16, int(math.pi * (rx + ry) / 10.0))
            for i in range(n):
                a = 2 * math.pi * i / n
                lx, ly = rx * math.cos(a), ry * math.sin(a)
                self.dot(cx + lx * cr - ly * sr, cy + lx * sr + ly * cr, radius=max(1.0, width * 0.65), alpha=alpha)
            return
        pts = []
        for i in range(segments + 1):
            a = 2 * math.pi * i / segments
            lx, ly = rx * math.cos(a), ry * math.sin(a)
            pts.append((cx + lx * cr - ly * sr, cy + lx * sr + ly * cr))
        self.polyline(pts, width=width, alpha=alpha, wobble=wobble)

    def dot(self, x: float, y: float, radius: float = 1.4, alpha: float = 0.85) -> None:
        r = max(0.7, radius)
        self.draw.ellipse([x - r, y - r, x + r, y + r], fill=self.ink(alpha))

    def fill_poly(self, pts: List[Tuple[float, float]], color: int = BG) -> None:
        self.draw.polygon(pts, fill=color)

    def stipple_disk(
        self,
        cx: float,
        cy: float,
        r: float,
        count: int,
        bias_angle: float = -0.8,
        alpha: float = 0.8,
    ) -> None:
        """Stipple a 3D sphere with directional shadow shading."""
        lx, ly = math.cos(bias_angle), math.sin(bias_angle)
        for _ in range(count):
            a = self.rng.uniform(0, 2 * math.pi)
            d = r * math.sqrt(self.rng.random())
            nx = (d * math.cos(a)) / max(1.0, r)
            ny = (d * math.sin(a)) / max(1.0, r)
            shade = 0.5 - 0.5 * (nx * lx + ny * ly)
            if self.rng.random() < (shade**1.35) * 0.95 + 0.04:
                self.dot(cx + nx * r, cy + ny * r, radius=self.rng.uniform(0.8, 1.5), alpha=alpha * (0.45 + 0.55 * shade))

    def star(
        self,
        cx: float,
        cy: float,
        r_outer: float,
        points: int = 8,
        alpha: float = 0.92,
    ) -> None:
        for i in range(points):
            a = i * math.pi / (points / 2) - math.pi / 2
            r = r_outer if i % 2 == 0 else r_outer * 0.55
            self.line(cx, cy, cx + r * math.cos(a), cy + r * math.sin(a), width=2.0 if i % 2 == 0 else 1.3, alpha=alpha, wobble=0.15)
        self.dot(cx, cy, radius=max(2.2, r_outer * 0.11), alpha=alpha)

    def crescent(self, cx: float, cy: float, r: float, tilt: float = -0.45, alpha: float = 0.92) -> None:
        # Draw crisp crescent outline + micro-stipple interior
        outer = []
        inner = []
        shift_x = r * 0.42 * math.cos(tilt)
        shift_y = r * 0.42 * math.sin(tilt)
        ri = r * 0.82
        for i in range(180):
            a = 2 * math.pi * i / 180
            px, py = cx + r * math.cos(a), cy + r * math.sin(a)
            if math.hypot(px - (cx + shift_x), py - (cy + shift_y)) >= ri:
                outer.append((px, py))
        for i in range(180):
            a = 2 * math.pi * i / 180
            px, py = cx + shift_x + ri * math.cos(a), cy + shift_y + ri * math.sin(a)
            if math.hypot(px - cx, py - cy) <= r:
                inner.append((px, py))
        if len(outer) > 3:
            # Sort by angle around crescent belly
            ca = tilt + math.pi
            outer.sort(key=lambda pt: ((math.atan2(pt[1] - cy, pt[0] - cx) - ca + math.pi) % (2 * math.pi)))
            self.polyline(outer, width=2.2, alpha=alpha, wobble=0.15)
        if len(inner) > 3:
            ca = tilt + math.pi
            inner.sort(key=lambda pt: ((math.atan2(pt[1] - cy, pt[0] - cx) - ca + math.pi) % (2 * math.pi)))
            self.polyline(inner, width=1.8, alpha=alpha * 0.88, wobble=0.15)
        # Fine stippling inside crescent
        for _ in range(int(r * 4.5)):
            px = cx + self.rng.uniform(-r, r)
            py = cy + self.rng.uniform(-r, r)
            if math.hypot(px - cx, py - cy) <= r - 1.5 and math.hypot(px - (cx + shift_x), py - (cy + shift_y)) >= ri + 1.5:
                self.dot(px, py, radius=1.0, alpha=0.75)

    def hatch_polygon(
        self,
        poly: List[Tuple[float, float]],
        spacing: float = 7.0,
        angle_deg: float = 45.0,
        width: float = 1.3,
        alpha: float = 0.72,
        cross: bool = False,
        wobble: float = 0.25,
    ) -> None:
        """Scanline-clipped parallel (or cross) engraving hatch lines inside any polygon."""
        if len(poly) < 3:
            return
        angles = [angle_deg, angle_deg + 72.0] if cross else [angle_deg]
        xs = [p[0] for p in poly]
        ys = [p[1] for p in poly]
        cx = (min(xs) + max(xs)) * 0.5
        cy = (min(ys) + max(ys)) * 0.5
        diag = math.hypot(max(xs) - min(xs), max(ys) - min(ys)) * 0.65 + 20.0

        for idx, ang in enumerate(angles):
            rad = math.radians(ang)
            ca, sa = math.cos(rad), math.sin(rad)
            # Rotate polygon into hatch-aligned space (horizontal scanlines)
            rpoly = [((p[0] - cx) * ca + (p[1] - cy) * sa, -(p[0] - cx) * sa + (p[1] - cy) * ca) for p in poly]
            min_y = min(p[1] for p in rpoly)
            max_y = max(p[1] for p in rpoly)
            sp = spacing if idx == 0 else spacing * 1.25
            y = min_y + sp * 0.5
            while y < max_y:
                intersections = []
                n = len(rpoly)
                for i in range(n):
                    p1 = rpoly[i]
                    p2 = rpoly[(i + 1) % n]
                    if (p1[1] <= y < p2[1]) or (p2[1] <= y < p1[1]):
                        x_int = p1[0] + (y - p1[1]) * (p2[0] - p1[0]) / (p2[1] - p1[1])
                        intersections.append(x_int)
                intersections.sort()
                for k in range(0, len(intersections) - 1, 2):
                    rx0, rx1 = intersections[k], intersections[k + 1]
                    if rx1 - rx0 < 2.0:
                        continue
                    # Rotate back to world space
                    x0 = cx + rx0 * ca - y * sa
                    y0 = cy + rx0 * sa + y * ca
                    x1 = cx + rx1 * ca - y * sa
                    y1 = cy + rx1 * sa + y * ca
                    self.line(x0, y0, x1, y1, width=width, alpha=alpha * (1.0 if idx == 0 else 0.72), wobble=wobble)
                y += sp

    def sunburst(
        self,
        cx: float,
        cy: float,
        r_in: float,
        r_out: float,
        count: int = 64,
        alpha: float = 0.65,
        angle_start: float = 0.0,
        angle_end: float = 2 * math.pi,
    ) -> None:
        for i in range(count):
            t = i / max(1, count - (1 if angle_end - angle_start < 6.2 else 0))
            a = angle_start + (angle_end - angle_start) * t
            r2 = r_out * (1.0 if i % 2 == 0 else 0.74) * self.rng.uniform(0.92, 1.04)
            r1 = r_in * self.rng.uniform(0.98, 1.05)
            # Tapered ray: draw inner thicker, outer finer
            rm = r1 + (r2 - r1) * 0.55
            self.line(cx + r1 * math.cos(a), cy + r1 * math.sin(a), cx + rm * math.cos(a), cy + rm * math.sin(a), width=1.6, alpha=alpha, wobble=0.15)
            self.line(cx + rm * math.cos(a), cy + rm * math.sin(a), cx + r2 * math.cos(a), cy + r2 * math.sin(a), width=1.0, alpha=alpha * 0.55, wobble=0.15)

    def ground_stipple(self, cx: float, cy: float, rx: float, ry: float, density: int = 650) -> None:
        for _ in range(density):
            a = self.rng.uniform(0, 2 * math.pi)
            d = math.sqrt(self.rng.random())
            px = cx + rx * d * math.cos(a)
            py = cy + ry * d * math.sin(a)
            fade = max(0.0, 1.0 - d * d)
            if self.rng.random() < fade + 0.12:
                self.dot(px, py, radius=self.rng.uniform(0.8, 1.7), alpha=0.35 + 0.55 * fade)

    def cypress_tree(self, cx: float, base_y: float, height: float, max_w: float) -> None:
        """Draw a finely hatched Mediterranean cypress silhouette."""
        left_pts = []
        right_pts = []
        steps = 36
        for i in range(steps + 1):
            t = i / steps  # 0 at base, 1 at tip
            y = base_y - t * height
            # Classic teardrop-flame cypress profile
            profile = math.sin(math.pi * (t**0.72)) * (1.0 - 0.15 * t)
            w = max_w * profile * (1.0 + 0.08 * math.sin(t * 28.0))
            left_pts.append((cx - w, y))
            right_pts.append((cx + w, y))
        poly = left_pts + list(reversed(right_pts))
        self.fill_poly(poly, BG)
        # Trunk
        tw = max(4.0, max_w * 0.14)
        self.fill_poly([(cx - tw, base_y), (cx + tw, base_y), (cx + tw * 0.7, base_y + height * 0.14), (cx - tw * 0.7, base_y + height * 0.14)], BG)
        self.hatch_polygon([(cx - tw, base_y), (cx + tw, base_y), (cx + tw * 0.7, base_y + height * 0.14), (cx - tw * 0.7, base_y + height * 0.14)], spacing=4.5, angle_deg=85, width=1.4, alpha=0.85)
        self.line(cx - tw, base_y, cx - tw * 0.7, base_y + height * 0.14, width=2.2, alpha=0.92)
        self.line(cx + tw, base_y, cx + tw * 0.7, base_y + height * 0.14, width=2.2, alpha=0.92)

        # Light left side, deeply crosshatched right side
        self.hatch_polygon(poly, spacing=6.5, angle_deg=-52, width=1.4, alpha=0.72)
        right_half = [(cx - max_w * 0.08, base_y - (i / steps) * height) for i in range(steps + 1)] + list(reversed(right_pts))
        self.hatch_polygon(right_half, spacing=5.2, angle_deg=35, width=1.5, alpha=0.82, cross=True)
        # Organic tufted needle stipples along silhouette
        for pt in left_pts[2:-1] + right_pts[2:-1]:
            for _ in range(3):
                self.dot(pt[0] + self.rng.uniform(-4, 4), pt[1] + self.rng.uniform(-4, 4), radius=1.3, alpha=0.82)
        self.polyline(poly, width=1.8, alpha=0.88, wobble=0.7, closed=True)

    def pointed_arch_pts(
        self,
        cx: float,
        base_y: float,
        half_w: float,
        spring_y: float,
        apex_y: float,
        steps: int = 32,
    ) -> List[Tuple[float, float]]:
        pts = [(cx - half_w, base_y), (cx - half_w, spring_y)]
        # Left ogee/pointed curve to apex
        p0 = (cx - half_w, spring_y)
        p1 = (cx - half_w, apex_y + (spring_y - apex_y) * 0.38)
        p2 = (cx - half_w * 0.30, apex_y + (spring_y - apex_y) * 0.08)
        p3 = (cx, apex_y)
        for i in range(1, steps + 1):
            t = i / steps
            mt = 1 - t
            pts.append((
                mt**3 * p0[0] + 3 * mt**2 * t * p1[0] + 3 * mt * t**2 * p2[0] + t**3 * p3[0],
                mt**3 * p0[1] + 3 * mt**2 * t * p1[1] + 3 * mt * t**2 * p2[1] + t**3 * p3[1],
            ))
        # Right mirror back down
        q0 = (cx, apex_y)
        q1 = (cx + half_w * 0.30, apex_y + (spring_y - apex_y) * 0.08)
        q2 = (cx + half_w, apex_y + (spring_y - apex_y) * 0.38)
        q3 = (cx + half_w, spring_y)
        for i in range(1, steps + 1):
            t = i / steps
            mt = 1 - t
            pts.append((
                mt**3 * q0[0] + 3 * mt**2 * t * q1[0] + 3 * mt * t**2 * q2[0] + t**3 * q3[0],
                mt**3 * q0[1] + 3 * mt**2 * t * q1[1] + 3 * mt * t**2 * q2[1] + t**3 * q3[1],
            ))
        pts.append((cx + half_w, base_y))
        return pts

    def save_book(self, slug: str) -> int:
        norm = normalize_copperplate(self.img)
        out_webp = OUT_DIR / f"{slug}.webp"
        return save_webp(norm, out_webp, quality=80)


# =============================================================================
# 20 BESPOKE TITLE-FAITHFUL COPPERPLATE ETCHING COMPOSITIONS
# =============================================================================

def draw_al_bayan_al_khalid() -> EtchingCanvas:
    """البيان الخالد — Classical reed calligraphy pen poised above unfurling parchment scroll & radiant celestial ink flow."""
    c = EtchingCanvas(103)
    cx = W * 0.5

    # Luminous subtle radial ink halo behind scroll top
    c.sunburst(cx, 540, r_in=90, r_out=310, count=56, alpha=0.45)

    # Unfurling parchment scroll below (rolled top & bottom cylinders + wavy parchment body)
    scroll_top = 735
    scroll_bot = 1045
    # Parchment sheet
    left_edge = [(cx - 175 + 14 * math.sin(t * math.pi), scroll_top + (scroll_bot - scroll_top) * t) for t in np.linspace(0, 1, 24)]
    right_edge = [(cx + 175 + 14 * math.sin(t * math.pi), scroll_top + (scroll_bot - scroll_top) * t) for t in np.linspace(1, 0, 24)]
    sheet = left_edge + right_edge
    c.fill_poly(sheet, BG)
    c.hatch_polygon(sheet, spacing=14, angle_deg=0, width=0.9, alpha=0.18)
    # Shadowed left margin inside scroll
    shadow_strip = left_edge + [(p[0] + 42, p[1]) for p in reversed(left_edge)]
    c.hatch_polygon(shadow_strip, spacing=7.0, angle_deg=45, width=1.1, alpha=0.48)
    c.polyline(sheet, width=2.4, alpha=0.9, closed=True)

    # Top and bottom rolled wooden/parchment scroll rods
    for ry, rh in [(scroll_top, 26), (scroll_bot, 28)]:
        rod = [(cx - 210, ry - rh), (cx + 210, ry - rh), (cx + 210, ry + rh), (cx - 210, ry + rh)]
        c.fill_poly(rod, BG)
        c.hatch_polygon([(cx - 210, ry), (cx + 210, ry), (cx + 210, ry + rh), (cx - 210, ry + rh)], spacing=5.5, angle_deg=12, width=1.4, alpha=0.72, cross=True)
        c.polyline(rod, width=2.5, alpha=0.92, closed=True)
        # Decorative spiral finials
        for sx in (cx - 210, cx + 210):
            c.ellipse(sx, ry, 14, rh, width=2.2, alpha=0.92)
            c.ellipse(sx, ry, 6, rh * 0.45, width=1.4, alpha=0.8)

    # Flowing abstract ornamental ribbons & tiny stars ascending from nib tip (no text)
    nib_x, nib_y = cx - 42, 845
    for k in range(5):
        off = (k - 2) * 26
        c.bezier(
            (nib_x, nib_y),
            (cx - 140 + off, 690 - k * 25),
            (cx + 150 - off, 560 - k * 22),
            (cx + off * 1.4, 340 + abs(k - 2) * 35),
            steps=48,
            width=1.8 if k == 2 else 1.2,
            alpha=0.82 if k == 2 else 0.55,
        )
    for sx, sy, sr in [(cx, 285, 36), (cx - 95, 410, 18), (cx + 110, 385, 22), (cx - 45, 505, 14), (cx + 68, 495, 15)]:
        c.star(sx, sy, sr, points=8, alpha=0.88)

    # Classical angled bamboo reed pen (qalam) poised diagonally across center-right
    ang = math.radians(-52)
    dx, dy = math.cos(ang), math.sin(ang)
    nx, ny = -dy, dx
    pen_len = 520
    pts_top = []
    pts_bot = []
    for i in range(40):
        t = i / 39
        dist = t * pen_len
        # Taper sharply at nib (t < 0.16), swell gently along reed shaft
        w = 3.0 + 18.0 * (t / 0.16) if t < 0.16 else 21.0 + 5.0 * math.sin(t * 2.5)
        px, py = nib_x + dx * dist, nib_y + dy * dist
        pts_top.append((px + nx * w, py + ny * w))
        pts_bot.append((px - nx * w, py - ny * w))
    pen_poly = pts_top + list(reversed(pts_bot))
    c.fill_poly(pen_poly, BG)
    # Crosshatch shadow half of cylinder
    mid_pts = [(nib_x + dx * (i / 39) * pen_len, nib_y + dy * (i / 39) * pen_len) for i in range(40)]
    shade_poly = mid_pts + list(reversed(pts_bot))
    c.hatch_polygon(shade_poly, spacing=5.0, angle_deg=-52 + 78, width=1.4, alpha=0.85, cross=True)
    c.hatch_polygon(pen_poly, spacing=8.0, angle_deg=-52, width=1.1, alpha=0.5)
    c.polyline(pen_poly, width=2.6, alpha=0.95, closed=True)
    # Bamboo reed joint rings
    for jt in (0.36, 0.70):
        jx, jy = nib_x + dx * (jt * pen_len), nib_y + dy * (jt * pen_len)
        c.line(jx - nx * 23, jy - ny * 23, jx + nx * 23, jy + ny * 23, width=3.2, alpha=0.9)
        c.line(jx - nx * 22 + dx * 6, jy - ny * 22 + dy * 6, jx + nx * 22 + dx * 6, jy + ny * 22 + dy * 6, width=1.6, alpha=0.75)
    # Ink slit at nib
    c.line(nib_x, nib_y, nib_x + dx * 58, nib_y + dy * 58, width=2.2, alpha=0.95)

    c.ground_stipple(cx, 1110, 210, 32, density=420)
    return c


def draw_adwa_quraniyya() -> EtchingCanvas:
    """أضواء قرآنية في سماء الوجدان — Open carved wooden bookstand (rehal) radiating celestial beams into starry crescent sky."""
    c = EtchingCanvas(104)
    cx = W * 0.5
    stand_y = 925

    # Ascending celestial fan of fine rays from the open pages
    c.sunburst(cx, stand_y - 35, r_in=45, r_out=540, count=54, alpha=0.62, angle_start=-math.pi * 0.92, angle_end=-math.pi * 0.08)

    # Crescent moon & constellation in upper sky
    c.crescent(cx, 355, r=56, tilt=-0.55, alpha=0.94)
    for sx, sy, sr in [
        (cx - 175, 435, 22), (cx + 185, 420, 24), (cx - 95, 285, 16),
        (cx + 108, 295, 15), (cx - 220, 560, 14), (cx + 225, 550, 16), (cx, 505, 28),
    ]:
        c.star(sx, sy, sr, points=8, alpha=0.86)
    # Faint constellation dotted arcs
    c.circle(cx, 520, 245, width=1.3, alpha=0.45, dotted=True)
    c.circle(cx, 520, 310, width=1.1, alpha=0.35, dotted=True)

    # Carved wooden Rehal (X-shaped folding Quran stand)
    # Left leg going down-right, right leg going down-left
    leg1 = [(cx - 225, stand_y - 72), (cx - 190, stand_y - 94), (cx + 158, stand_y + 165), (cx + 115, stand_y + 185)]
    leg2 = [(cx + 225, stand_y - 72), (cx + 190, stand_y - 94), (cx - 158, stand_y + 165), (cx - 115, stand_y + 185)]
    for poly, ang in [(leg2, -38), (leg1, 38)]:
        c.fill_poly(poly, BG)
        c.hatch_polygon(poly, spacing=6.0, angle_deg=ang, width=1.4, alpha=0.78, cross=True)
        c.polyline(poly, width=2.8, alpha=0.95, closed=True)

    # Open book resting gracefully in the V cradle of the rehal
    # Left page stack + right page stack
    for side in (-1, 1):
        # Curved open page fan (5 layered leaf edges)
        for layer in range(5):
            dy = layer * 7
            c.bezier(
                (cx, stand_y - 12 + dy),
                (cx + side * 75, stand_y - 68 + dy * 0.7),
                (cx + side * 168, stand_y - 78 + dy * 0.5),
                (cx + side * 238, stand_y - 108 + dy),
                width=2.3 if layer == 0 else 1.4,
                alpha=0.95 if layer == 0 else 0.72,
            )
        # Page thickness shading
        edge = [
            (cx, stand_y - 12),
            (cx + side * 238, stand_y - 108),
            (cx + side * 238, stand_y - 80),
            (cx, stand_y + 18),
        ]
        c.hatch_polygon(edge, spacing=6.5, angle_deg=side * 22, width=1.1, alpha=0.45)

    # Delicate stippled shadow on floor beneath stand
    c.ground_stipple(cx, stand_y + 195, 220, 32, density=580)
    return c


def draw_khawatir_al_fatiha() -> EtchingCanvas:
    """خواطر من وحي سورة الفاتحة — Exquisite open pointed Islamic archway doorway opening onto a sunlit dawn path."""
    c = EtchingCanvas(105)
    cx = W * 0.5
    base_y = 1090
    spring_y = 650
    apex_y = 335

    # Dawn sunburst rising behind the open doorway
    c.sunburst(cx, 665, r_in=35, r_out=255, count=48, alpha=0.58, angle_start=-math.pi * 0.98, angle_end=-math.pi * 0.02)
    c.circle(cx, 665, 42, width=2.0, alpha=0.82)

    # Straight sunlit stone path receding through the open doorway to the horizon
    horizon_y = 705
    c.line(cx - 180, horizon_y, cx + 180, horizon_y, width=1.6, alpha=0.65)
    # Path edges converging cleanly
    c.line(cx - 26, horizon_y, cx - 155, base_y + 70, width=2.2, alpha=0.88)
    c.line(cx + 26, horizon_y, cx + 155, base_y + 70, width=2.2, alpha=0.88)
    # Perspective stepping stones
    for i in range(1, 14):
        t = (i / 14) ** 1.65
        py = horizon_y + (base_y + 60 - horizon_y) * t
        pw = 24 + 125 * t
        c.line(cx - pw, py, cx + pw, py, width=1.2 + 0.8 * t, alpha=0.55 + 0.3 * t)

    # Outer architectural doorway surround (stepped Islamic portal frame)
    outer_w = 278
    inner_w = 192
    outer_top = 275
    frame_poly = [
        (cx - outer_w, base_y), (cx - outer_w, outer_top),
        (cx + outer_w, outer_top), (cx + outer_w, base_y),
        (cx + inner_w, base_y),
    ]
    arch_inner = c.pointed_arch_pts(cx, base_y, inner_w, spring_y, apex_y, steps=36)
    # Build spandrel & jamb polygons cleanly
    left_jamb = [(cx - outer_w, base_y), (cx - outer_w, outer_top), (cx, outer_top), (cx, apex_y)] + list(reversed(arch_inner[:38]))
    right_jamb = [(cx, apex_y), (cx, outer_top), (cx + outer_w, outer_top), (cx + outer_w, base_y)] + list(reversed(arch_inner[37:]))

    for poly, side in [(left_jamb, -1), (right_jamb, 1)]:
        c.fill_poly(poly, BG)
        c.hatch_polygon(poly, spacing=7.0, angle_deg=45 * side, width=1.25, alpha=0.62, cross=(side == 1))
        c.polyline(poly, width=2.4, alpha=0.94, closed=True)

    # Concentric recessed arch moldings (3 stepped bands)
    for k, (dw, da) in enumerate([(0, 0), (16, 18), (32, 36)]):
        pts = c.pointed_arch_pts(cx, base_y, inner_w + dw, spring_y - dw * 0.3, apex_y - da, steps=36)
        c.polyline(pts, width=2.8 if k == 0 else 1.8, alpha=0.95 - k * 0.1)

    # Geometric ornamental medallions in upper spandrels
    for sx in (cx - 185, cx + 185):
        c.circle(sx, 395, 36, width=2.0, alpha=0.88)
        c.circle(sx, 395, 24, width=1.4, alpha=0.75)
        c.star(sx, 395, 22, points=8, alpha=0.85)

    # Slender flanking column shafts & capitals
    for side in (-1, 1):
        col_x = cx + side * (inner_w + 14)
        c.line(col_x, spring_y, col_x, base_y, width=2.6, alpha=0.92)
        c.line(col_x + side * 14, spring_y, col_x + side * 14, base_y, width=1.8, alpha=0.82)
        # Capital
        cap = [(col_x - 16, spring_y - 16), (col_x + 16, spring_y - 16), (col_x + 12, spring_y + 12), (col_x - 12, spring_y + 12)]
        c.fill_poly(cap, BG)
        c.hatch_polygon(cap, spacing=4.5, angle_deg=0, width=1.3, alpha=0.8)
        c.polyline(cap, width=2.2, alpha=0.92, closed=True)

    c.ground_stipple(cx, base_y + 45, 285, 36, density=620)
    return c


def draw_nahwa_aqida_sahiha() -> EtchingCanvas:
    """نحو عقيدة صحيحة — Antique engraved brass compass rose atop carved cornerstone pointing straight north to zenith star."""
    c = EtchingCanvas(106)
    cx, cy = W * 0.5, 680

    # North zenith star & vertical meridian guide beam
    c.star(cx, 255, 52, points=8, alpha=0.95)
    c.line(cx, 315, cx, cy - 235, width=1.5, alpha=0.58)
    for y in range(340, int(cy - 240), 22):
        c.dot(cx, y, radius=1.3, alpha=0.65)

    # Solid carved stone cornerstone plinth beneath the compass
    base_top = 955
    plinth_top = [(cx - 210, base_top), (cx, base_top - 52), (cx + 210, base_top), (cx, base_top + 52)]
    plinth_left = [(cx - 210, base_top), (cx, base_top + 52), (cx, base_top + 162), (cx - 210, base_top + 110)]
    plinth_right = [(cx, base_top + 52), (cx + 210, base_top), (cx + 210, base_top + 110), (cx, base_top + 162)]
    c.fill_poly(plinth_top, BG)
    c.hatch_polygon(plinth_top, spacing=11, angle_deg=15, width=1.0, alpha=0.35)
    c.fill_poly(plinth_left, BG)
    c.hatch_polygon(plinth_left, spacing=7.0, angle_deg=15, width=1.3, alpha=0.62)
    c.fill_poly(plinth_right, BG)
    c.hatch_polygon(plinth_right, spacing=5.5, angle_deg=-15, width=1.45, alpha=0.82, cross=True)
    for p in (plinth_top, plinth_left, plinth_right):
        c.polyline(p, width=2.4, alpha=0.94, closed=True)

    # Ornate compass bezel rings
    for r, w, a, dot in [(225, 3.0, 0.95, False), (206, 2.0, 0.88, False), (188, 1.5, 0.78, False), (174, 1.4, 0.65, True), (105, 1.6, 0.72, False)]:
        c.circle(cx, cy, r, width=w, alpha=a, dotted=dot)

    # 72 degree tick marks around outer brass ring
    for i in range(72):
        a = 2 * math.pi * i / 72
        r0 = 188 if i % 6 == 0 else 194
        c.line(cx + r0 * math.cos(a), cy + r0 * math.sin(a), cx + 206 * math.cos(a), cy + 206 * math.sin(a), width=1.8 if i % 6 == 0 else 1.1, alpha=0.85)

    # 16-point sculptural faceted compass rose (alternating dark-hatched & crisp-white halves!)
    for layer_pts, r_tip, r_waist in [(8, 148, 34), (4, 196, 42)]:
        step_ang = 2 * math.pi / layer_pts
        offset = -math.pi / 2 if layer_pts == 4 else -math.pi / 2 + math.pi / 4
        for i in range(layer_pts):
            a = offset + i * step_ang
            a_l = a - step_ang * 0.28
            a_r = a + step_ang * 0.28
            tip = (cx + r_tip * math.cos(a), cy + r_tip * math.sin(a))
            wl = (cx + r_waist * math.cos(a_l), cy + r_waist * math.sin(a_l))
            wr = (cx + r_waist * math.cos(a_r), cy + r_waist * math.sin(a_r))
            half_dark = [(cx, cy), tip, wr]
            half_light = [(cx, cy), wl, tip]
            c.fill_poly(half_light, BG)
            c.fill_poly(half_dark, BG)
            c.hatch_polygon(half_dark, spacing=4.2, angle_deg=math.degrees(a) + 35, width=1.45, alpha=0.88, cross=True)
            c.polyline(half_light, width=2.0, alpha=0.94, closed=True)
            c.polyline(half_dark, width=2.0, alpha=0.94, closed=True)

    # Center compass jewel hub
    c.circle(cx, cy, 18, width=2.4, alpha=0.95)
    c.stipple_disk(cx, cy, 16, count=120)
    c.ground_stipple(cx, base_top + 178, 225, 34, density=520)
    return c


def draw_al_radd_ala_shubuhat() -> EtchingCanvas:
    """الرد على شبهات العصر — Tall engraved stone lighthouse cutting clean beams through dark swirling mist & stormy sea."""
    c = EtchingCanvas(108)
    cx = W * 0.5
    lantern_y = 475
    base_y = 955

    # Two crisp sweeping symmetrical beams of light from lantern room
    for side in (-1, 1):
        for i in range(18):
            ang = math.radians(-14 + i * 1.65)
            dx = side * math.cos(ang)
            dy = math.sin(ang)
            r0 = 42
            r1 = 360 + 40 * math.sin(i * 0.4)
            c.line(cx + dx * r0, lantern_y + dy * r0, cx + dx * r1, lantern_y + dy * r1, width=1.4 if i in (0, 17) else 1.0, alpha=0.72 if i in (0, 17) else 0.42)

    # Tapered stone lighthouse tower
    top_w, bot_w = 48, 92
    tower = [(cx - top_w, lantern_y + 42), (cx + top_w, lantern_y + 42), (cx + bot_w, base_y), (cx - bot_w, base_y)]
    c.fill_poly(tower, BG)
    # Masonry horizontal stone courses
    for i in range(1, 18):
        t = i / 18
        y = (lantern_y + 42) + (base_y - (lantern_y + 42)) * t
        hw = top_w + (bot_w - top_w) * t
        c.line(cx - hw, y, cx + hw, y, width=1.2, alpha=0.58)
    # Right-side cylindrical shading crosshatch
    shadow_t = [(cx + 8, lantern_y + 42), (cx + top_w, lantern_y + 42), (cx + bot_w, base_y), (cx + 18, base_y)]
    c.hatch_polygon(shadow_t, spacing=5.2, angle_deg=35, width=1.45, alpha=0.84, cross=True)
    c.polyline(tower, width=2.8, alpha=0.96, closed=True)
    # Tall narrow windows
    for wy in (600, 725, 850):
        win = [(cx - 10, wy - 18), (cx + 10, wy - 18), (cx + 10, wy + 18), (cx - 10, wy + 18)]
        c.fill_poly(win, c.ink(0.92))

    # Gallery deck & glass lantern cupola + dome
    deck = [(cx - 70, lantern_y + 30), (cx + 70, lantern_y + 30), (cx + 58, lantern_y + 48), (cx - 58, lantern_y + 48)]
    c.fill_poly(deck, BG)
    c.hatch_polygon(deck, spacing=4.5, angle_deg=0, width=1.4, alpha=0.85)
    c.polyline(deck, width=2.4, alpha=0.95, closed=True)
    # Glass lantern mullions
    c.polyline([(cx - 42, lantern_y + 30), (cx - 42, lantern_y - 34), (cx + 42, lantern_y - 34), (cx + 42, lantern_y + 30)], width=2.4, alpha=0.94)
    for mx in (-20, 0, 20):
        c.line(cx + mx, lantern_y - 34, cx + mx, lantern_y + 30, width=1.5, alpha=0.8)
    # Glowing core star
    c.star(cx, lantern_y - 2, 22, points=8, alpha=0.95)
    # Dome cupola & finial
    dome = c.pointed_arch_pts(cx, lantern_y - 34, 46, lantern_y - 54, lantern_y - 105, steps=20)
    c.fill_poly(dome, BG)
    c.hatch_polygon(dome, spacing=4.5, angle_deg=45, width=1.4, alpha=0.85, cross=True)
    c.polyline(dome, width=2.4, alpha=0.95, closed=True)
    c.line(cx, lantern_y - 105, cx, lantern_y - 142, width=2.2, alpha=0.95)

    # Rocky outcrop & swirling engraved sea waves below
    rock = [(cx - 185, base_y + 52), (cx - 125, base_y - 12), (cx + 115, base_y - 8), (cx + 195, base_y + 58), (cx, base_y + 82)]
    c.fill_poly(rock, BG)
    c.hatch_polygon(rock, spacing=5.0, angle_deg=62, width=1.5, alpha=0.88, cross=True)
    c.polyline(rock, width=2.4, alpha=0.94, closed=True)

    # Engraved crashing ocean waves & mist lines
    for row in range(9):
        y = base_y + 32 + row * 24
        span = 340 - row * 26
        pts = [(cx + x, y + 11 * math.sin(x * 0.032 + row * 0.9)) for x in np.linspace(-span, span, 48)]
        c.polyline(pts, width=2.0 - row * 0.1, alpha=0.85 - row * 0.06)
    c.ground_stipple(cx, base_y + 115, 290, 95, density=550)
    return c


def draw_haqiqat_al_khalq() -> EtchingCanvas:
    """حقيقة الخلق ونظرية التطور — Masterpiece golden-ratio logarithmic nautilus spiral & cosmic sacred geometry."""
    c = EtchingCanvas(109)
    cx, cy = W * 0.5, 700

    # Delicate stippled cosmic halo & sacred concentric rings
    for r, dot in [(310, True), (275, False), (242, True), (195, False)]:
        c.circle(cx, cy, r, width=1.4 if not dot else 1.5, alpha=0.52 if not dot else 0.65, dotted=dot)
    c.sunburst(cx, cy, r_in=242, r_out=350, count=72, alpha=0.35)

    # Golden-ratio logarithmic Nautilus shell (3.2 full turns + 28 curved internal septa chambers!)
    b = 0.215
    a0 = 6.0
    theta_max = 3.25 * 2 * math.pi
    outer_pts = []
    for i in range(420):
        th = theta_max * i / 419
        r = a0 * math.exp(b * th)
        if r > 265:
            break
        outer_pts.append((cx + r * math.cos(th - 0.8), cy + r * math.sin(th - 0.8)))

    # Draw chambers (curved septa walls + delicate stippled gradients inside each chamber)
    n_chambers = 30
    for k in range(4, n_chambers):
        th = theta_max * (k / n_chambers)
        r_out = a0 * math.exp(b * th)
        r_in = a0 * math.exp(b * max(0.0, th - 2 * math.pi))
        if r_out > 260:
            continue
        ang = th - 0.8
        p0 = (cx + r_in * math.cos(ang), cy + r_in * math.sin(ang))
        p2 = (cx + r_out * math.cos(ang), cy + r_out * math.sin(ang))
        mid_r = (r_in + r_out) * 0.52
        p1 = (cx + mid_r * math.cos(ang - 0.34), cy + mid_r * math.sin(ang - 0.34))
        c.quad(p0, p1, p2, steps=18, width=1.9, alpha=0.86)
        # Fine growth-line hatching inside outer rim of chamber
        for g in range(1, 5):
            tg = th - (g / 5) * (theta_max / n_chambers)
            rg_out = a0 * math.exp(b * tg)
            rg_in = rg_out * 0.72
            c.line(
                cx + rg_in * math.cos(tg - 0.8),
                cy + rg_in * math.sin(tg - 0.8),
                cx + rg_out * math.cos(tg - 0.8),
                cy + rg_out * math.sin(tg - 0.8),
                width=1.0,
                alpha=0.42 + 0.08 * g,
            )
            # Fine stipple near inner wall
            for _ in range(max(4, int(r_out * 0.08))):
                rr = c.rng.uniform(r_in + 2, r_out - 2)
                aa = ang - c.rng.uniform(0.0, 0.22)
                if c.rng.random() < 0.65:
                    c.dot(cx + rr * math.cos(aa), cy + rr * math.sin(aa), radius=1.0, alpha=0.68)

    # Crisp thick shell outer spiral ridge
    c.polyline(outer_pts, width=3.0, alpha=0.96, wobble=0.25)

    # Subtle 4 cardinal stars on outer geometric orbit
    for a in (0, math.pi / 2, math.pi, 3 * math.pi / 2):
        c.star(cx + 310 * math.cos(a), cy + 310 * math.sin(a), 18, points=8, alpha=0.82)
    return c


def draw_nafkhat_al_baath() -> EtchingCanvas:
    """نفخة البعث — Cracked dry earth mound bursting into a blossoming spring almond branch & rising wind swirls."""
    c = EtchingCanvas(110)
    cx = W * 0.5
    mound_y = 975

    # Soft hatched morning sun halo behind upper blossoms
    sun_y = 420
    for y in range(sun_y - 125, sun_y + 125, 7):
        dy = y - sun_y
        if abs(dy) < 125:
            dx = math.sqrt(125**2 - dy**2)
            c.line(cx - dx, y, cx + dx, y, width=1.0, alpha=0.28)
    c.circle(cx, sun_y, 125, width=1.2, alpha=0.45)

    # Organic cracked dry earth mound at bottom (smooth craggy contour fading softly into stipple)
    mound_top = []
    for i in range(41):
        t = i / 40.0
        x = cx - 250 + 500 * t
        arch = math.sin(math.pi * t) ** 0.72
        crag = 12 * math.sin(t * 17.0) + 7 * math.cos(t * 29.0)
        dip = -26 * math.exp(-((t - 0.5) * 10.0) ** 2)  # central crack cleft
        y = mound_y + 42 - arch * 92 + crag * arch - dip
        mound_top.append((x, y))
    mound_bot = [
        (cx + 250 - 500 * (i / 24.0), mound_y + 42 + 48 * math.sin(math.pi * (i / 24.0)) ** 0.8)
        for i in range(25)
    ]
    mound_pts = mound_top + mound_bot
    c.fill_poly(mound_pts, BG)
    c.hatch_polygon(mound_pts, spacing=5.5, angle_deg=26, width=1.35, alpha=0.68, cross=True)
    c.ground_stipple(cx, mound_y + 42, 230, 52, density=520)
    c.polyline(mound_top, width=2.4, alpha=0.94, wobble=0.7)
    # Deep fissures radiating from central crack
    for crack in [
        [(cx, mound_y - 26), (cx - 18, mound_y + 12), (cx - 58, mound_y + 46)],
        [(cx, mound_y - 26), (cx + 16, mound_y + 18), (cx + 68, mound_y + 52)],
        [(cx - 18, mound_y + 12), (cx + 6, mound_y + 60)],
    ]:
        c.polyline(crack, width=3.0, alpha=0.96, wobble=1.1)

    # Deep branching roots below mound
    for side in (-1, 1):
        for r_idx in range(4):
            c.bezier(
                (cx, mound_y + 65),
                (cx + side * (25 + r_idx * 25), mound_y + 125),
                (cx + side * (45 + r_idx * 38), mound_y + 165),
                (cx + side * (35 + r_idx * 48), mound_y + 215 + r_idx * 12),
                width=2.0 - r_idx * 0.3,
                alpha=0.82 - r_idx * 0.1,
            )

    # Graceful vigorous blossoming branch rising out of the cracked earth
    stem = c.bezier((cx, mound_y - 36), (cx - 38, 760), (cx + 42, 570), (cx - 14, 345), steps=48, width=5.0, alpha=0.95)
    # Sub-branches
    branches = [
        ((cx - 12, 745), (cx - 95, 685), (cx - 145, 605), (cx - 185, 520)),
        ((cx + 14, 650), (cx + 105, 595), (cx + 155, 515), (cx + 195, 435)),
        ((cx + 4, 530), (cx - 65, 465), (cx - 115, 415), (cx - 140, 340)),
        ((cx + 2, 465), (cx + 75, 410), (cx + 112, 355), (cx + 130, 295)),
    ]
    blossom_centers = [(cx - 14, 345)]
    for b0, b1, b2, b3 in branches:
        pts = c.bezier(b0, b1, b2, b3, steps=28, width=2.8, alpha=0.92)
        blossom_centers.append(b3)
        blossom_centers.append(pts[len(pts) // 2])

    # Crisp botanical 5-petal almond blossoms + veined leaves
    for bx, by in blossom_centers:
        for p in range(5):
            a = p * 2 * math.pi / 5 + c.rng.uniform(-0.15, 0.15)
            tip = (bx + 26 * math.cos(a), by + 26 * math.sin(a))
            left = (bx + 15 * math.cos(a - 0.52), by + 15 * math.sin(a - 0.52))
            right = (bx + 15 * math.cos(a + 0.52), by + 15 * math.sin(a + 0.52))
            petal = [(bx, by), left, tip, right]
            c.fill_poly(petal, BG)
            c.line(bx, by, bx + 17 * math.cos(a), by + 17 * math.sin(a), width=1.1, alpha=0.65)
            c.polyline(petal, width=1.8, alpha=0.92, closed=True)
        c.dot(bx, by, radius=3.5, alpha=0.95)

    # Flowing ascending breeze currents ("The Breath")
    for k in range(4):
        yk = 820 - k * 115
        c.bezier((cx - 270, yk + 45), (cx - 90, yk - 45), (cx + 95, yk + 35), (cx + 275, yk - 55), width=1.2, alpha=0.45)

    return c


def draw_tawhidname() -> EtchingCanvas:
    """توحيدنامه — Luminous central solar orb surrounded by infinite delicate concentric astrolabe mandala rings."""
    c = EtchingCanvas(111)
    cx, cy = W * 0.5, H * 0.49

    # Radiant fine sunbeams
    c.sunburst(cx, cy, r_in=72, r_out=365, count=96, alpha=0.52)

    # Concentric orbital & geometric rings
    for r, w, a, dot in [
        (345, 1.3, 0.55, True), (315, 2.0, 0.82, False), (282, 1.3, 0.65, False),
        (240, 1.8, 0.78, True), (192, 2.2, 0.88, False), (138, 1.6, 0.82, False),
        (74, 2.8, 0.96, False),
    ]:
        c.circle(cx, cy, r, width=w, alpha=a, dotted=dot)

    # Interwoven 8-fold Islamic sacred geometry (two rotated squares + 16-point star lace)
    for r_sq in (192, 282):
        for rot in (0.0, math.pi / 4):
            pts = [(cx + r_sq * math.cos(rot + k * math.pi / 2), cy + r_sq * math.sin(rot + k * math.pi / 2)) for k in range(4)]
            c.polyline(pts, width=2.0, alpha=0.86, closed=True)
            # Inner double hairline
            pts2 = [(cx + (r_sq - 10) * math.cos(rot + k * math.pi / 2), cy + (r_sq - 10) * math.sin(rot + k * math.pi / 2)) for k in range(4)]
            c.polyline(pts2, width=1.2, alpha=0.62, closed=True)

    # Stippled luminous core sphere
    c.fill_poly([(cx + 73 * math.cos(a), cy + 73 * math.sin(a)) for a in np.linspace(0, 2 * math.pi, 60)], BG)
    c.stipple_disk(cx, cy, 72, count=520, bias_angle=-0.9, alpha=0.78)
    c.circle(cx, cy, 74, width=2.8, alpha=0.95)
    c.star(cx, cy, 38, points=8, alpha=0.9)

    # Tiny orbital beads at 8 cardinal intersections
    for i in range(8):
        a = i * math.pi / 4
        px, py = cx + 315 * math.cos(a), cy + 315 * math.sin(a)
        c.fill_poly([(px + 10 * math.cos(t), py + 10 * math.sin(t)) for t in np.linspace(0, 2 * math.pi, 20)], BG)
        c.circle(px, py, 10, width=1.8, alpha=0.9)
        c.stipple_disk(px, py, 9, count=45)
    return c


def draw_taranim_al_ruh() -> EtchingCanvas:
    """ترانيم الروح — Slender Sufi reed flute (ney) leaning diagonally beside an engraved rose, with ethereal acoustic wave ribbons."""
    c = EtchingCanvas(115)
    cx = W * 0.5

    # Delicate pointed Islamic arch silhouette behind (echoing ref_2_book_10!)
    arch = c.pointed_arch_pts(cx, 940, 238, 560, 255, steps=36)
    arch2 = c.pointed_arch_pts(cx, 940, 258, 555, 232, steps=36)
    c.polyline(arch, width=2.2, alpha=0.85)
    c.polyline(arch2, width=1.8, alpha=0.78)
    # Fine hatching between the double arch rim
    for i in range(2, len(arch) - 2, 2):
        c.line(arch[i][0], arch[i][1], arch2[i][0], arch2[i][1], width=1.1, alpha=0.55)

    # Ethereal ascending musical acoustic waves drifting upward from the flute
    for k in range(9):
        x_base = cx - 95 + k * 24
        pts = [(x_base + 18 * math.sin(y * 0.025 + k * 0.7), y) for y in np.linspace(420, 930, 60)]
        c.polyline(pts, width=1.25, alpha=0.45 + 0.15 * math.sin(k))

    # Classical Sufi reed flute (ney) angled gracefully from bottom-left to top-right
    x0, y0 = cx - 125, 1085
    x1, y1 = cx + 135, 395
    ang = math.atan2(y1 - y0, x1 - x0)
    dx, dy = math.cos(ang), math.sin(ang)
    nx, ny = -dy, dx
    flute_len = math.hypot(x1 - x0, y1 - y0)
    hw = 17.5

    flute_poly = [
        (x0 + nx * hw, y0 + ny * hw),
        (x1 + nx * (hw * 0.92), y1 + ny * (hw * 0.92)),
        (x1 - nx * (hw * 0.92), y1 - ny * (hw * 0.92)),
        (x0 - nx * hw, y0 - ny * hw),
    ]
    c.fill_poly(flute_poly, BG)
    # Cylindrical right-side shading
    shade = [
        (x0, y0), (x1, y1),
        (x1 - nx * (hw * 0.92), y1 - ny * (hw * 0.92)),
        (x0 - nx * hw, y0 - ny * hw),
    ]
    c.hatch_polygon(shade, spacing=4.5, angle_deg=math.degrees(ang) + 80, width=1.4, alpha=0.86, cross=True)
    c.hatch_polygon(flute_poly, spacing=7.0, angle_deg=math.degrees(ang), width=1.0, alpha=0.45)
    c.polyline(flute_poly, width=2.6, alpha=0.96, closed=True)

    # Mouthpiece (bashpare) at top
    mp = [
        (x1 + nx * 21, y1 + ny * 21),
        (x1 + dx * 34 + nx * 16, y1 + dy * 34 + ny * 16),
        (x1 + dx * 34 - nx * 16, y1 + dy * 34 - ny * 16),
        (x1 - nx * 21, y1 - ny * 21),
    ]
    c.fill_poly(mp, BG)
    c.hatch_polygon(mp, spacing=4.0, angle_deg=math.degrees(ang) + 90, width=1.5, alpha=0.88)
    c.polyline(mp, width=2.4, alpha=0.95, closed=True)

    # 7 traditional bamboo nodes + 6 finger holes
    for t in np.linspace(0.12, 0.88, 7):
        px, py = x0 + dx * flute_len * t, y0 + dy * flute_len * t
        c.line(px - nx * 19, py - ny * 19, px + nx * 19, py + ny * 19, width=2.8, alpha=0.9)
    for t in np.linspace(0.24, 0.62, 6):
        px, py = x0 + dx * flute_len * t, y0 + dy * flute_len * t
        c.dot(px, py, radius=5.5, alpha=0.92)

    # Delicate stippled base shadow
    c.ground_stipple(cx - 20, 1100, 175, 28, density=450)
    return c


def draw_alwan_wa_zilal() -> EtchingCanvas:
    """ألوان وظلال — Sculptural solitary tree on a sunlit hillock casting an intricate mirror-hatched shadow into a calm oval pond."""
    c = EtchingCanvas(116)
    cx = W * 0.5
    water_y = 775

    # Soft sunlit disk behind left side of tree
    c.circle(cx - 95, 455, 86, width=1.6, alpha=0.65)
    c.sunburst(cx - 95, 455, r_in=92, r_out=185, count=36, alpha=0.38)

    # Graceful olive/cypress tree standing above water_y
    c.cypress_tree(cx + 12, water_y - 25, height=405, max_w=78)

    # Small hatched knoll bank
    bank = [
        (cx - 265, water_y), (cx - 165, water_y - 34), (cx + 10, water_y - 44),
        (cx + 175, water_y - 28), (cx + 275, water_y),
    ]
    c.fill_poly(bank + [(cx + 275, water_y + 10), (cx - 265, water_y + 10)], BG)
    c.hatch_polygon(bank, spacing=6.0, angle_deg=18, width=1.3, alpha=0.72)
    c.polyline(bank, width=2.4, alpha=0.94)

    # Inverted shimmering crosshatched shadow reflection in still oval pond below!
    steps = 44
    for i in range(steps):
        t = i / steps
        y = water_y + 18 + t * 380
        # Mirrored cypress silhouette profile broken into horizontal water ripples
        profile = math.sin(math.pi * (t**0.72)) * (1.0 - 0.15 * t)
        hw = 78 * profile * (1.0 + 0.25 * math.sin(i * 1.4))
        shift = 12 + 24 * t + 10 * math.sin(i * 0.85)
        alpha = max(0.18, 0.82 * (1.0 - t * 0.65))
        c.line(cx + shift - hw, y, cx + shift + hw, y, width=2.2 if i % 2 == 0 else 1.4, alpha=alpha)
        # Surrounding tranquil pond ripples
        pond_w = 270 * math.sin(math.pi * min(1.0, t * 0.92 + 0.08))
        if i % 2 == 0 and pond_w > 30:
            c.line(cx - pond_w, y, cx + shift - hw - 18, y, width=1.0, alpha=0.32 * (1.0 - t * 0.5))
            c.line(cx + shift + hw + 18, y, cx + pond_w, y, width=1.0, alpha=0.32 * (1.0 - t * 0.5))
    return c


def draw_sarh_al_ruh() -> EtchingCanvas:
    """ونحن نقيم صرح الروح — Classical Ottoman domed sanctuary with twin minarets & delicate architectural plumb lines."""
    c = EtchingCanvas(117)
    cx = W * 0.5
    base_y = 1045

    # Fine architectural drafting plumb & symmetry lines extending upward
    c.line(cx, 225, cx, 390, width=1.2, alpha=0.55)
    for sx in (cx - 245, cx + 245):
        c.line(sx, 330, sx, base_y, width=1.0, alpha=0.32)

    # Central ribbed main dome
    dome_y = 655
    dome = c.pointed_arch_pts(cx, dome_y, 165, dome_y - 35, 455, steps=32)
    c.fill_poly(dome, BG)
    c.hatch_polygon(dome, spacing=6.5, angle_deg=72, width=1.35, alpha=0.72)
    # Shadow side of dome
    right_dome = [(cx, 455), (cx, dome_y)] + list(reversed(dome[33:]))
    c.hatch_polygon(right_dome, spacing=5.0, angle_deg=25, width=1.4, alpha=0.82, cross=True)
    c.polyline(dome, width=2.6, alpha=0.95, closed=True)
    # Finial crescent on main dome
    c.line(cx, 455, cx, 398, width=2.4, alpha=0.95)
    c.crescent(cx, 386, r=14, tilt=-0.3, alpha=0.95)

    # Flanking half-domes
    for side in (-1, 1):
        hd = c.pointed_arch_pts(cx + side * 145, 755, 78, 730, 625, steps=20)
        c.fill_poly(hd, BG)
        c.hatch_polygon(hd, spacing=6.0, angle_deg=45 * side, width=1.3, alpha=0.72)
        c.polyline(hd, width=2.2, alpha=0.92, closed=True)

    # Sanctuary colonnade facade with 5 graceful pointed portico arches
    facade = [(cx - 235, 755), (cx + 235, 755), (cx + 235, base_y), (cx - 235, base_y)]
    c.fill_poly(facade, BG)
    c.hatch_polygon(facade, spacing=8.5, angle_deg=0, width=1.1, alpha=0.45)
    c.polyline(facade, width=2.6, alpha=0.95, closed=True)
    for k in range(-2, 3):
        ax = cx + k * 82
        aw = 32 if k == 0 else 26
        arch = c.pointed_arch_pts(ax, base_y, aw, 865, 810 if k == 0 else 825, steps=16)
        c.fill_poly(arch, BG)
        c.hatch_polygon(arch, spacing=4.2, angle_deg=45, width=1.4, alpha=0.88, cross=True)
        c.polyline(arch, width=2.2, alpha=0.94, closed=True)

    # Twin slender Ottoman minarets flanking both sides
    for side in (-1, 1):
        mx = cx + side * 245
        shaft = [(mx - 17, 505), (mx + 17, 505), (mx + 22, base_y), (mx - 22, base_y)]
        c.fill_poly(shaft, BG)
        c.hatch_polygon([(mx, 505), (mx + 17, 505), (mx + 22, base_y), (mx, base_y)], spacing=4.5, angle_deg=60, width=1.3, alpha=0.82)
        c.polyline(shaft, width=2.3, alpha=0.95, closed=True)
        # Balcony (sherefe)
        for by in (575, 685):
            bal = [(mx - 28, by - 10), (mx + 28, by - 10), (mx + 21, by + 12), (mx - 21, by + 12)]
            c.fill_poly(bal, BG)
            c.hatch_polygon(bal, spacing=4.0, angle_deg=0, width=1.3, alpha=0.82)
            c.polyline(bal, width=2.0, alpha=0.94, closed=True)
        # Conical lead spire
        spire = [(mx - 17, 505), (mx, 392), (mx + 17, 505)]
        c.fill_poly(spire, BG)
        c.hatch_polygon(spire, spacing=4.0, angle_deg=78, width=1.4, alpha=0.88)
        c.polyline(spire, width=2.2, alpha=0.95, closed=True)
        c.line(mx, 392, mx, 355, width=2.0, alpha=0.95)

    c.ground_stipple(cx, base_y + 34, 310, 32, density=560)
    return c


def draw_ishraqat_al_amal() -> EtchingCanvas:
    """إشراقات الأمل في دياجي الحزن والأسى — Parting storm clouds beaming dawn light onto a serene floating lotus blossom."""
    c = EtchingCanvas(118)
    cx = W * 0.5
    water_y = 955

    # Crisp diagonal shafts of dawn light breaking down from center gap
    for i in range(28):
        t = (i / 27) - 0.5
        x0 = cx + t * 85
        x1 = cx + t * 440
        c.line(x0, 415, x1, water_y - 10, width=1.4 if abs(t) < 0.25 else 1.0, alpha=0.65 - abs(t) * 0.65)

    # Soft organic etched storm cloud banks parting at center (layered wispy horizontal hatching + upper scalloped edges)
    for side in (-1, 1):
        puffs = [
            (cx + side * 95, 458, 52), (cx + side * 158, 432, 74),
            (cx + side * 235, 452, 82), (cx + side * 298, 492, 62),
        ]
        # Draw smooth wispy cloud hatching fading softly at outer & lower edges
        for pcx, pcy, pr in puffs:
            for row_i in range(-int(pr * 0.65), int(pr * 0.65), 6):
                frac = abs(row_i) / (pr * 0.68)
                if frac >= 0.98:
                    continue
                hw = pr * math.sqrt(max(0.0, 1.0 - frac * frac)) * c.rng.uniform(0.88, 1.08)
                y = pcy + row_i
                shade = 0.38 + 0.45 * max(0.0, (row_i / (pr * 0.68) + 0.5))
                c.line(pcx - hw, y, pcx + hw, y, width=1.45, alpha=min(0.85, shade), wobble=0.8)
            # Soft upper scalloped cumulus rim arc
            arc = [(pcx + pr * math.cos(a), pcy + pr * 0.66 * math.sin(a)) for a in np.linspace(-math.pi * 0.92, -math.pi * 0.08, 22)]
            c.polyline(arc, width=1.6, alpha=0.76, wobble=0.9)

    # Radiant sun star in the clearing between the parted clouds
    c.star(cx, 375, 44, points=8, alpha=0.95)

    # Calm rippled water below & serene blooming lotus illuminated by the light shaft
    for row in range(11):
        y = water_y + row * 19
        span = 310 - row * 22
        c.line(cx - span, y, cx + span, y, width=1.5 if row == 0 else 1.1, alpha=0.78 - row * 0.055)

    # Floating lotus pad & multi-petal lotus flower at water_y
    pad = [(cx + 125 * math.cos(a), water_y + 12 + 24 * math.sin(a)) for a in np.linspace(0, 2 * math.pi, 36)]
    c.fill_poly(pad, BG)
    c.hatch_polygon(pad, spacing=5.5, angle_deg=12, width=1.3, alpha=0.72)
    c.polyline(pad, width=2.2, alpha=0.92, closed=True)

    # Layered lotus petals
    for ang_deg, plen, pw in [(-56, 86, 22), (56, 86, 22), (-32, 98, 25), (32, 98, 25), (0, 108, 28)]:
        rad = math.radians(ang_deg - 90)
        ca, sa = math.cos(rad), math.sin(rad)
        nx, ny = -sa, ca
        bx, by = cx, water_y + 6
        tip = (bx + plen * ca, by + plen * sa)
        ml = (bx + plen * 0.52 * ca + pw * nx, by + plen * 0.52 * sa + pw * ny)
        mr = (bx + plen * 0.52 * ca - pw * nx, by + plen * 0.52 * sa - pw * ny)
        petal = [(bx, by), ml, tip, mr]
        c.fill_poly(petal, BG)
        c.hatch_polygon([(bx, by), tip, mr], spacing=5.5, angle_deg=ang_deg + 45, width=1.1, alpha=0.58)
        c.polyline(petal, width=2.2, alpha=0.95, closed=True)

    return c


def draw_al_istiqama() -> EtchingCanvas:
    """الاستقامة في العمل والدعوة — Perfectly upright cypress rooted deeply in rock while swirling wind bends wild grasses around it."""
    c = EtchingCanvas(121)
    cx = W * 0.5
    base_y = 955

    # Sweeping curved gale wind-stream lines blowing left-to-right across the canvas
    for i in range(14):
        y = 330 + i * 48
        c.bezier((110, y + 32), (340, y - 36), (610, y + 28), (850, y - 24), width=1.25, alpha=0.45)

    # Tall, commanding, razor-straight cypress standing completely vertical & unmoved
    c.cypress_tree(cx, base_y - 25, height=625, max_w=72)

    # Organic curved rocky hillock & deep gripping roots
    rock_top = [
        (cx - 215 + 430 * (i / 36.0), base_y + 24 - 46 * (math.sin(math.pi * (i / 36.0)) ** 0.85) + 6 * math.sin(i * 1.1))
        for i in range(37)
    ]
    rock_bot = [
        (cx + 215 - 430 * (i / 24.0), base_y + 24 + 42 * (math.sin(math.pi * (i / 24.0)) ** 0.75))
        for i in range(25)
    ]
    rock = rock_top + rock_bot
    c.fill_poly(rock, BG)
    c.hatch_polygon(rock, spacing=5.5, angle_deg=22, width=1.35, alpha=0.72, cross=True)
    c.ground_stipple(cx, base_y + 34, 210, 44, density=520)
    c.polyline(rock_top, width=2.3, alpha=0.94, wobble=0.7)

    # Bent wild grasses leaning strongly to the right in the wind
    for gx in range(-210, 215, 16):
        if abs(gx) < 22:
            continue
        gy = base_y + c.rng.uniform(-6, 22)
        h = c.rng.uniform(45, 95)
        c.quad((cx + gx, gy), (cx + gx + h * 0.45, gy - h * 0.68), (cx + gx + h * 0.95, gy - h * 0.52), width=1.6, alpha=0.82)

    # Deep exposed roots below rock
    for k in range(-4, 5):
        c.bezier(
            (cx + k * 10, base_y + 62),
            (cx + k * 28, base_y + 125),
            (cx + k * 38, base_y + 165),
            (cx + k * 46, base_y + 215 + abs(k) * 8),
            width=2.2 - abs(k) * 0.25,
            alpha=0.86 - abs(k) * 0.08,
        )
    return c


def draw_al_mawazin() -> EtchingCanvas:
    """الموازين — Antique brass balance scale in exact serene equilibrium cradling a feather and a glowing star."""
    c = EtchingCanvas(122)
    cx = W * 0.5
    pivot_y = 435
    beam_w = 255
    pan_y = 855

    # Top suspension ring & vertical finial rod
    c.circle(cx, 295, 28, width=3.2, alpha=0.95)
    c.circle(cx, 295, 20, width=1.6, alpha=0.82)
    c.line(cx, 323, cx, pivot_y, width=3.2, alpha=0.95)

    # Central pedestal needle & ornate balance stand column
    c.line(cx, pivot_y, cx, 1085, width=4.0, alpha=0.92)
    # Turned baluster swellings on central stand
    for sy, rx, ry in [(pivot_y, 20, 20), (585, 16, 26), (765, 22, 34), (965, 28, 38)]:
        pts = [(cx + rx * math.cos(a), sy + ry * math.sin(a)) for a in np.linspace(0, 2 * math.pi, 32)]
        c.fill_poly(pts, BG)
        c.hatch_polygon([(cx, sy - ry), (cx + rx, sy - ry), (cx + rx, sy + ry), (cx, sy + ry)], spacing=4.0, angle_deg=35, width=1.3, alpha=0.82)
        c.polyline(pts, width=2.2, alpha=0.95, closed=True)

    # Stepped circular base plinth
    for dy, bw in [(1065, 92), (1085, 125), (1105, 152)]:
        c.ellipse(cx, dy, bw, 18, width=2.2, alpha=0.92)
    c.ground_stipple(cx, 1126, 185, 26, density=450)

    # Ornate horizontal sculpted balance beam (perfectly level!)
    beam = [
        (cx - beam_w, pivot_y), (cx - 110, pivot_y - 16), (cx, pivot_y - 26),
        (cx + 110, pivot_y - 16), (cx + beam_w, pivot_y),
        (cx + 110, pivot_y + 12), (cx, pivot_y + 18), (cx - 110, pivot_y + 12),
    ]
    c.fill_poly(beam, BG)
    c.hatch_polygon(beam, spacing=4.5, angle_deg=45, width=1.3, alpha=0.72)
    c.polyline(beam, width=2.8, alpha=0.96, closed=True)
    # Vertical equilibrium pointer spire
    c.polyline([(cx - 8, pivot_y - 26), (cx, pivot_y - 88), (cx + 8, pivot_y - 26)], width=2.2, alpha=0.95, closed=True)

    # Left & Right suspension chains + shaded hemispherical brass pans
    for side in (-1, 1):
        px = cx + side * beam_w
        c.circle(px, pivot_y + 12, 10, width=2.2, alpha=0.92)
        # 3 taut fine chains down to pan rim
        for dx_pan in (-95, 0, 95):
            c.line(px, pivot_y + 22, px + dx_pan, pan_y, width=1.6, alpha=0.86, wobble=0.2)
        # Shallow hemispherical pan bowl
        pan_top = [(px + 98 * math.cos(a), pan_y + 15 * math.sin(a)) for a in np.linspace(0, 2 * math.pi, 36)]
        bowl_pts = [(px + 98 * math.cos(a), pan_y + 48 * math.sin(a)) for a in np.linspace(0, math.pi, 28)]
        bowl_poly = [(px - 98, pan_y)] + list(reversed(bowl_pts)) + [(px + 98, pan_y)]
        c.fill_poly(bowl_poly, BG)
        c.hatch_polygon(bowl_poly, spacing=5.0, angle_deg=35, width=1.4, alpha=0.82, cross=True)
        c.polyline(bowl_poly, width=2.5, alpha=0.95, closed=True)
        c.fill_poly(pan_top, BG)
        c.polyline(pan_top, width=2.2, alpha=0.94, closed=True)

    # Left pan holds a finely etched feather; Right pan holds a glowing 8-point star
    lx = cx - beam_w
    c.quad((lx - 58, pan_y + 2), (lx, pan_y - 34), (lx + 62, pan_y - 46), width=2.2, alpha=0.95)
    for k in range(18):
        t = 0.15 + 0.8 * (k / 17)
        fx = lx - 58 + 120 * t
        fy = pan_y + 2 - 48 * (t**0.8)
        c.line(fx, fy, fx - 14, fy - 18 * math.sin(math.pi * t), width=1.2, alpha=0.82)
        c.line(fx, fy, fx + 12, fy + 14 * math.sin(math.pi * t), width=1.2, alpha=0.82)

    rx = cx + beam_w
    c.star(rx, pan_y - 38, 42, points=8, alpha=0.95)
    c.circle(rx, pan_y - 38, 52, width=1.1, alpha=0.42, dotted=True)
    return c


def draw_al_mawshur_1() -> EtchingCanvas:
    """الموشور — Faceted 3D glass triangular prism floating centrally, refracting 1 crisp beam into 7 diverging rays."""
    c = EtchingCanvas(123)
    cx, cy = W * 0.5, 705

    # Single sharp incoming light beam from left hitting left prism face
    hit_l = (cx - 98, cy + 8)
    c.line(65, cy + 72, hit_l[0], hit_l[1], width=4.0, alpha=0.94)
    c.line(65, cy + 62, hit_l[0], hit_l[1] - 8, width=1.3, alpha=0.58)
    c.line(65, cy + 82, hit_l[0], hit_l[1] + 8, width=1.3, alpha=0.58)

    # 7 diverging finely hatched refracted rays emerging from right prism face!
    for i in range(7):
        frac = i / 6.0
        sy = (cy - 30) + frac * 78
        sx = cx + 68 + frac * 42
        ey = (cy - 185) + frac * 420
        ex = W - 62
        # Each spectrum band rendered as a subtly hatched fine copperplate ribbon!
        band = [(sx, sy - 4), (ex, ey - 14), (ex, ey + 14), (sx, sy + 4)]
        c.hatch_polygon(band, spacing=6.5 + (i % 3) * 1.5, angle_deg=-25 + i * 11, width=1.0, alpha=0.45 + 0.08 * (i % 2))
        c.line(sx, sy, ex, ey, width=1.8 if i in (0, 3, 6) else 1.3, alpha=0.84)

    # Crisp 3D faceted crystal prism (front equilateral triangle + recessed rear depth facet)
    top = (cx - 12, cy - 215)
    bl = (cx - 210, cy + 165)
    br = (cx + 185, cy + 165)
    depth_dx, depth_dy = 48, -28
    top2 = (top[0] + depth_dx, top[1] + depth_dy)
    br2 = (br[0] + depth_dx, br[1] + depth_dy)

    # Side 3D beveled face (heavily crosshatched glass refraction shadow)
    side_face = [top, top2, br2, br]
    c.fill_poly(side_face, BG)
    c.hatch_polygon(side_face, spacing=5.0, angle_deg=60, width=1.45, alpha=0.84, cross=True)
    c.polyline(side_face, width=2.4, alpha=0.95, closed=True)

    # Front glass triangle face with internal white beam dispersion lines
    front = [top, bl, br]
    c.fill_poly(front, BG)
    # Delicate specular edge shading inside glass
    inner_shade = [top, bl, (cx - 135, cy + 165), (cx - 12, cy - 125)]
    c.hatch_polygon(inner_shade, spacing=7.5, angle_deg=62, width=1.1, alpha=0.42)
    # Internal refracting lines inside crystal
    for i in range(7):
        frac = i / 6.0
        c.line(hit_l[0], hit_l[1], cx + 68 + frac * 42, (cy - 30) + frac * 78, width=1.1, alpha=0.52)
    c.polyline(front, width=3.2, alpha=0.96, closed=True)
    # Inner bevel reflection edge
    c.polyline([(cx - 12, cy - 186), (cx - 184, cy + 148), (cx + 158, cy + 148)], width=1.3, alpha=0.6, closed=True)

    # Celestial circle framing the floating prism
    c.circle(cx, cy + 15, 295, width=1.3, alpha=0.42, dotted=True)
    return c


def draw_min_al_badhra() -> EtchingCanvas:
    """من البذرة إلى الثمرة — Poetic botanical cross-section: cracked seed & deep roots rising into flourishing pomegranate tree."""
    c = EtchingCanvas(126)
    cx = W * 0.5
    soil_y = 955

    # Horizontal earth line & soil stippling
    c.line(cx - 295, soil_y, cx + 295, soil_y, width=2.2, alpha=0.88)
    c.ground_stipple(cx, soil_y + 52, 265, 58, density=620)

    # Split botanical seed nestled just beneath soil line
    seed = [(cx - 34, soil_y + 18), (cx - 18, soil_y - 6), (cx + 18, soil_y - 6), (cx + 34, soil_y + 18), (cx, soil_y + 44)]
    c.fill_poly(seed, BG)
    c.hatch_polygon(seed, spacing=4.5, angle_deg=40, width=1.4, alpha=0.85, cross=True)
    c.polyline(seed, width=2.6, alpha=0.95, closed=True)

    # Intricate deep branching roots descending below seed
    def draw_root(x, y, ang, length, depth):
        if depth <= 0 or length < 14:
            return
        x2 = x + length * math.cos(ang)
        y2 = y + length * math.sin(ang)
        mx = (x + x2) * 0.5 + c.rng.uniform(-12, 12)
        my = (y + y2) * 0.5 + c.rng.uniform(-6, 6)
        c.quad((x, y), (mx, my), (x2, y2), width=max(1.0, depth * 0.72), alpha=0.88)
        draw_root(x2, y2, ang - c.rng.uniform(0.28, 0.52), length * 0.68, depth - 1)
        draw_root(x2, y2, ang + c.rng.uniform(0.28, 0.52), length * 0.68, depth - 1)

    draw_root(cx, soil_y + 38, math.pi * 0.5, 72, 4)
    draw_root(cx - 14, soil_y + 30, math.pi * 0.68, 64, 3)
    draw_root(cx + 14, soil_y + 30, math.pi * 0.32, 64, 3)

    # Sculpted upward trunk & graceful branching canopy
    trunk = [(cx - 20, soil_y), (cx - 12, 685), (cx + 12, 685), (cx + 22, soil_y)]
    c.fill_poly(trunk, BG)
    c.hatch_polygon(trunk, spacing=4.5, angle_deg=86, width=1.4, alpha=0.85)
    c.polyline(trunk, width=2.6, alpha=0.95, closed=True)

    # Branching boughs & lush stippled foliage clusters
    boughs = [
        ((cx, 690), (cx - 65, 610), (cx - 155, 555)),
        ((cx, 690), (cx + 68, 605), (cx + 160, 545)),
        ((cx, 690), (cx - 35, 555), (cx - 95, 445)),
        ((cx, 690), (cx + 38, 550), (cx + 102, 438)),
        ((cx, 690), (cx - 8, 520), (cx, 395)),
    ]
    for b0, b1, b2 in boughs:
        c.quad(b0, b1, b2, width=3.2, alpha=0.94)

    # Rich engraved botanical crown lobes
    clusters = [
        (cx, 385, 92), (cx - 108, 440, 88), (cx + 110, 435, 90),
        (cx - 172, 535, 78), (cx + 175, 530, 80), (cx - 75, 535, 76),
        (cx + 78, 532, 78), (cx, 485, 86),
    ]
    for fx, fy, fr in clusters:
        poly = [(fx + fr * (1.0 + 0.09 * math.sin(a * 7)) * math.cos(a), fy + fr * 0.82 * (1.0 + 0.08 * math.cos(a * 5)) * math.sin(a)) for a in np.linspace(0, 2 * math.pi, 42)]
        c.fill_poly(poly, BG)
        c.hatch_polygon(poly, spacing=6.2, angle_deg=38, width=1.25, alpha=0.62)
        c.stipple_disk(fx, fy, fr * 0.82, count=140, bias_angle=-0.9)
        c.polyline(poly, width=1.9, alpha=0.9, wobble=0.7, closed=True)

    # 5 ripe hanging pomegranate fruits highlighted cleanly in the canopy!
    for px, py in [(cx - 115, 465), (cx + 125, 455), (cx, 412), (cx - 58, 545), (cx + 65, 540)]:
        pts = [(px + 20 * math.cos(a), py + 20 * math.sin(a)) for a in np.linspace(0, 2 * math.pi, 24)]
        c.fill_poly(pts, BG)
        c.stipple_disk(px, py, 19, count=110)
        c.circle(px, py, 20, width=2.2, alpha=0.95)
        # Crown calyx at bottom of pomegranate
        c.polyline([(px - 7, py + 20), (px - 4, py + 27), (px, py + 22), (px + 4, py + 27), (px + 7, py + 20)], width=1.8, alpha=0.92)
    return c


def draw_al_ghuraba() -> EtchingCanvas:
    """الغرباء — Solitary glowing lantern resting on a quiet moonlit desert ridge beneath a vast starry dome."""
    c = EtchingCanvas(127)
    cx = W * 0.5
    ridge_y = 875

    # Vast quiet night-sky constellation arc & crisp crescent moon above
    c.crescent(cx - 145, 345, r=48, tilt=-0.5, alpha=0.94)
    for sx, sy, sr in [
        (cx + 165, 325, 22), (cx + 55, 265, 16), (cx - 210, 485, 15),
        (cx + 220, 475, 18), (cx - 55, 415, 13), (cx + 110, 425, 14),
    ]:
        c.star(sx, sy, sr, points=8, alpha=0.84)
    # Faint celestial dome arc
    pts_arc = [(cx + 335 * math.cos(a), 640 + 335 * math.sin(a)) for a in np.linspace(-math.pi * 0.92, -math.pi * 0.08, 72)]
    c.polyline(pts_arc, width=1.2, alpha=0.38)

    # Smooth organic sweeping desert dune ridge fading gracefully into stippled oval vignette
    ridge_top = []
    for i in range(65):
        t = i / 64.0
        x = cx - 320 + 640 * t
        crest = math.sin(math.pi * t) ** 1.15
        y = ridge_y + 92 - 96 * crest + 10 * math.sin(t * 7.5) * crest
        ridge_top.append((x, y))
    ridge_bot = [
        (cx + 320 - 640 * (i / 48.0), ridge_y + 92 + 145 * (math.sin(math.pi * (i / 48.0)) ** 0.85))
        for i in range(49)
    ]
    ridge_poly = ridge_top + ridge_bot
    c.fill_poly(ridge_poly, BG)
    # Soft curved dune contour lines descending down the slope
    for k in range(1, 14):
        frac = k / 14.0
        pts_d = []
        for i in range(65):
            t = i / 64.0
            tx, ty = ridge_top[i]
            bx, by = ridge_bot[int((1.0 - t) * 48)]
            pts_d.append((tx, ty + (by - ty) * frac))
        c.polyline(pts_d, width=1.2, alpha=0.62 * (1.0 - frac * 0.72), wobble=0.5)
    # Right shadowed lee slope of desert dune
    r_shade = ridge_top[32:] + ridge_bot[:25] + [(cx, ridge_y + 235)]
    c.hatch_polygon(r_shade, spacing=5.8, angle_deg=-26, width=1.35, alpha=0.68)
    c.ground_stipple(cx, ridge_y + 130, 290, 95, density=620)
    c.polyline(ridge_top, width=2.4, alpha=0.94)

    # Solitary wayfarer's brass hand lantern glowing peacefully at ridge crest
    lx, ly = cx, ridge_y - 108
    c.sunburst(lx, ly, r_in=52, r_out=225, count=48, alpha=0.52)
    # Lantern body
    body = [(lx - 42, ly - 58), (lx + 42, ly - 58), (lx + 52, ly + 62), (lx - 52, ly + 62)]
    c.fill_poly(body, BG)
    c.polyline(body, width=2.8, alpha=0.96, closed=True)
    # Glass bars & glowing flame inside
    for bx in (-22, 22):
        c.line(lx + bx, ly - 58, lx + bx * 1.2, ly + 62, width=1.6, alpha=0.82)
    flame = [(lx, ly - 32), (lx + 15, ly + 8), (lx, ly + 28), (lx - 15, ly + 8)]
    c.fill_poly(flame, BG)
    c.polyline(flame, width=2.2, alpha=0.95, closed=True)
    c.dot(lx, ly + 8, radius=5.0, alpha=0.92)
    # Cap dome + carrying ring + base
    cap = c.pointed_arch_pts(lx, ly - 58, 52, ly - 78, ly - 122, steps=18)
    c.fill_poly(cap, BG)
    c.hatch_polygon(cap, spacing=4.2, angle_deg=45, width=1.4, alpha=0.86, cross=True)
    c.polyline(cap, width=2.4, alpha=0.95, closed=True)
    c.circle(lx, ly - 138, 17, width=2.6, alpha=0.94)
    base = [(lx - 62, ly + 62), (lx + 62, ly + 62), (lx + 70, ly + 92), (lx - 70, ly + 92)]
    c.fill_poly(base, BG)
    c.hatch_polygon(base, spacing=4.2, angle_deg=0, width=1.4, alpha=0.86)
    c.polyline(base, width=2.4, alpha=0.95, closed=True)
    return c


def draw_kalimat_shahida() -> EtchingCanvas:
    """كلمات شاهدة — Antique faceted glass inkwell with tall feather quill poised inside, flanked by tied parchment scrolls."""
    c = EtchingCanvas(128)
    cx = W * 0.5
    base_y = 975

    # Two tied parchment scrolls resting quietly behind/beside inkwell
    for sx, sy, w_s in [(cx - 185, base_y - 34, 155), (cx + 185, base_y - 34, 155)]:
        sc = [(sx - w_s * 0.5, sy - 24), (sx + w_s * 0.5, sy - 24), (sx + w_s * 0.5, sy + 24), (sx - w_s * 0.5, sy + 24)]
        c.fill_poly(sc, BG)
        c.hatch_polygon([(sx - w_s * 0.5, sy), (sx + w_s * 0.5, sy), (sx + w_s * 0.5, sy + 24), (sx - w_s * 0.5, sy + 24)], spacing=5.0, angle_deg=12, width=1.3, alpha=0.72)
        c.polyline(sc, width=2.2, alpha=0.92, closed=True)
        # Rolled end & ribbon band
        c.ellipse(sx - w_s * 0.5, sy, 11, 24, width=2.0, alpha=0.9)
        c.ellipse(sx + w_s * 0.5, sy, 11, 24, width=2.0, alpha=0.9)
        c.line(sx - 6, sy - 25, sx - 6, sy + 25, width=2.8, alpha=0.92)
        c.line(sx + 6, sy - 25, sx + 6, sy + 25, width=2.8, alpha=0.92)

    # Tall gracefully curving goose-feather quill standing out of inkwell
    q_pts = c.bezier((cx, base_y - 125), (cx + 22, 695), (cx + 88, 490), (cx + 172, 295), steps=56, width=3.4, alpha=0.96)
    # Individual fine feather barbs on both sides of the rachis spine!
    for i in range(10, len(q_pts)):
        t = (i - 10) / max(1, len(q_pts) - 11)
        px, py = q_pts[i]
        # Tangent
        tx = q_pts[i][0] - q_pts[i - 1][0]
        ty = q_pts[i][1] - q_pts[i - 1][1]
        norm = math.hypot(tx, ty) or 1.0
        tx, ty = tx / norm, ty / norm
        nx, ny = -ty, tx
        # Asymmetric natural vane profile (wider on trailing side, natural notch at t=0.62)
        env = math.sin(math.pi * (t**0.78))
        notch = 0.45 if 0.60 < t < 0.64 else 1.0
        len_l = 86 * env * notch
        len_r = 56 * env
        # Barbs angle upward along quill direction
        c.line(px, py, px + (nx * 0.72 + tx * 0.68) * len_l, py + (ny * 0.72 + ty * 0.68) * len_l, width=1.45, alpha=0.86, wobble=0.35)
        c.line(px, py, px + (-nx * 0.72 + tx * 0.68) * len_r, py + (-ny * 0.72 + ty * 0.68) * len_r, width=1.45, alpha=0.86, wobble=0.35)

    # Faceted antique glass inkwell (octagonal base + cylindrical collar)
    neck = [(cx - 38, base_y - 175), (cx + 38, base_y - 175), (cx + 34, base_y - 135), (cx - 34, base_y - 135)]
    body_l = [(cx - 72, base_y - 135), (cx - 34, base_y - 135), (cx - 46, base_y), (cx - 102, base_y - 18)]
    body_c = [(cx - 34, base_y - 135), (cx + 34, base_y - 135), (cx + 46, base_y), (cx - 46, base_y)]
    body_r = [(cx + 34, base_y - 135), (cx + 72, base_y - 135), (cx + 102, base_y - 18), (cx + 46, base_y)]

    for poly, sp, cr in [(body_l, 7.0, False), (body_c, 6.0, False), (body_r, 4.5, True), (neck, 4.5, True)]:
        c.fill_poly(poly, BG)
        c.hatch_polygon(poly, spacing=sp, angle_deg=45, width=1.35, alpha=0.78 if cr else 0.58, cross=cr)
        c.polyline(poly, width=2.6, alpha=0.96, closed=True)
    # Dark ink level visible inside glass
    ink_lvl = [(cx - 90, base_y - 52), (cx + 90, base_y - 52), (cx + 100, base_y - 18), (cx + 46, base_y), (cx - 46, base_y), (cx - 100, base_y - 18)]
    c.hatch_polygon(ink_lvl, spacing=3.8, angle_deg=0, width=1.6, alpha=0.88, cross=True)

    c.ground_stipple(cx, base_y + 32, 275, 34, density=580)
    return c


def draw_mawaqif_zaman_al_mihna() -> EtchingCanvas:
    """مواقف في زمن المحنة — Heavy forged iron anchor planted steadfastly on seabed rock amidst towering curling storm waves."""
    c = EtchingCanvas(132)
    cx = W * 0.5
    base_y = 1040

    # Symmetrical curling storm waves arching on both sides (fine copperplate crest claws & mist stipples)
    for side in (-1, 1):
        for w_idx in range(18):
            off = w_idx * 13
            c.bezier(
                (cx + side * (48 + off * 0.42), base_y - 6 - w_idx * 3),
                (cx + side * (162 + off * 0.78), base_y - 140 - w_idx * 11),
                (cx + side * (308 + off * 0.46), base_y - 315 - w_idx * 14),
                (cx + side * (168 + off * 0.22), base_y - 392 - w_idx * 8),
                steps=40,
                width=1.9 if w_idx < 5 else 1.25,
                alpha=0.86 - w_idx * 0.035,
            )
        # Delicate curling wave-crest wisps & sea-spray stippling (no bubble circles!)
        for k in range(7):
            fx = cx + side * (165 + k * 24)
            fy = base_y - 395 - k * 12
            c.quad(
                (fx, fy),
                (fx - side * 22, fy - 24),
                (fx - side * 38, fy + 10),
                width=1.7,
                alpha=0.82 - k * 0.06,
            )
            for _ in range(18):
                c.dot(fx + c.rng.uniform(-34, 34), fy + c.rng.uniform(-36, 20), radius=c.rng.uniform(0.9, 1.8), alpha=0.65)

    # Heavy forged iron anchor planted steadfastly at center!
    top_y = 335
    # Top ring
    c.circle(cx, top_y, 38, width=5.5, alpha=0.95)
    c.circle(cx, top_y, 26, width=2.0, alpha=0.82)
    # Crossbar stock
    stock = [(cx - 145, top_y + 72), (cx + 145, top_y + 72), (cx + 145, top_y + 98), (cx - 145, top_y + 98)]
    c.fill_poly(stock, BG)
    c.hatch_polygon(stock, spacing=4.5, angle_deg=45, width=1.4, alpha=0.86, cross=True)
    c.polyline(stock, width=2.8, alpha=0.96, closed=True)
    for sx in (cx - 145, cx + 145):
        c.circle(sx, top_y + 85, 16, width=2.4, alpha=0.95)

    # Vertical heavy shank
    shank = [(cx - 16, top_y + 38), (cx + 16, top_y + 38), (cx + 22, base_y - 24), (cx - 22, base_y - 24)]
    c.fill_poly(shank, BG)
    c.hatch_polygon(shank, spacing=4.5, angle_deg=25, width=1.5, alpha=0.88, cross=True)
    c.polyline(shank, width=3.0, alpha=0.96, closed=True)

    # Sweeping anchor arms & pointed spade flukes
    outer_arc = [(cx + 215 * math.cos(a), base_y - 215 + 215 * math.sin(a)) for a in np.linspace(math.pi * 0.14, math.pi * 0.86, 40)]
    inner_arc = [(cx + 178 * math.cos(a), base_y - 215 + 178 * math.sin(a)) for a in np.linspace(math.pi * 0.86, math.pi * 0.14, 40)]
    arms = outer_arc + inner_arc
    c.fill_poly(arms, BG)
    c.hatch_polygon(arms, spacing=4.8, angle_deg=45, width=1.45, alpha=0.86, cross=True)
    c.polyline(arms, width=2.8, alpha=0.96, closed=True)

    # Left & Right barbed flukes
    for side in (-1, 1):
        ax = cx + side * 196 * math.cos(math.pi * 0.14)
        ay = base_y - 215 + 196 * math.sin(math.pi * 0.14)
        fluke = [(ax - side * 14, ay - 62), (ax + side * 38, ay + 12), (ax - side * 26, ay + 22)]
        c.fill_poly(fluke, BG)
        c.hatch_polygon(fluke, spacing=4.2, angle_deg=60 * side, width=1.4, alpha=0.88, cross=True)
        c.polyline(fluke, width=2.6, alpha=0.96, closed=True)

    c.ground_stipple(cx, base_y + 36, 285, 42, density=650)
    return c


def draw_al_jarra_al_mashrukha() -> EtchingCanvas:
    """الجرة المشروخة — Antique terracotta water pitcher with a fine crack trickling water drops that bloom tiny wildflowers."""
    c = EtchingCanvas(133)
    cx = W * 0.5 - 24
    cy = 680

    # Classic sculpted clay amphora/pitcher silhouette (slightly tilted gracefully by 12 deg)
    tilt = math.radians(14)
    ct, st = math.cos(tilt), math.sin(tilt)

    def rot(lx, ly):
        return (cx + lx * ct - ly * st, cy + lx * st + ly * ct)

    # Smooth classical terracotta amphora/pitcher curve (60 smooth samples via analytic vase profile!)
    def jar_radius(y: float) -> float:
        # y in [-235, 225]: flared lip -> narrow neck -> full rounded belly -> tapered foot
        t = (y + 235.0) / 460.0  # 0 at mouth, 1 at foot
        lip = 22.0 * math.exp(-((t / 0.06) ** 2))
        neck = 48.0
        belly = 136.0 * (math.sin(math.pi * max(0.0, min(1.0, (t - 0.16) / 0.88))) ** 1.25)
        foot = 28.0 * math.exp(-(((1.0 - t) / 0.08) ** 2))
        return neck + lip + belly + foot * 0.4

    ys = np.linspace(-235, 225, 64)
    profile = [(float(y), jar_radius(float(y))) for y in ys]
    left_p = [rot(-r, y) for y, r in profile]
    right_p = [rot(r, y) for y, r in reversed(profile)]
    jar_poly = left_p + right_p

    # Curved side handle on left
    h_outer = [rot(-50 - 82 * math.sin(t * math.pi), -180 + 190 * t) for t in np.linspace(0, 1, 28)]
    h_inner = [rot(-50 - 54 * math.sin(t * math.pi), -160 + 150 * t) for t in np.linspace(1, 0, 28)]
    handle = h_outer + h_inner
    c.fill_poly(handle, BG)
    c.hatch_polygon(handle, spacing=4.5, angle_deg=45, width=1.4, alpha=0.84, cross=True)
    c.polyline(handle, width=2.6, alpha=0.95, closed=True)

    # Main pitcher body with smooth curved contour hatching wrapping around cylindrical belly!
    c.fill_poly(jar_poly, BG)
    for y_c in np.linspace(-220, 215, 42):
        r_c = jar_radius(float(y_c))
        # Curved latitude contour arc giving true 3D roundness
        arc_pts = [
            rot(r_c * math.cos(a), float(y_c) + 14.0 * math.sin(a))
            for a in np.linspace(0.05, math.pi * 0.56, 16)
        ]
        c.polyline(arc_pts, width=1.25, alpha=0.68, wobble=0.2)
    right_shadow = [rot(16, y) for y, _ in profile] + right_p
    c.hatch_polygon(right_shadow, spacing=5.2, angle_deg=-38, width=1.35, alpha=0.76, cross=True)
    # Decorative subtle potter's wheel bands around shoulder
    for ry in (-145, -132, -32, -20):
        rr = jar_radius(float(ry))
        band_pts = [rot(rr * math.cos(a), float(ry) + 12.0 * math.sin(a)) for a in np.linspace(0.0, math.pi, 22)]
        c.polyline(band_pts, width=1.5, alpha=0.72, wobble=0.2)
    c.polyline(jar_poly, width=3.0, alpha=0.96, closed=True)
    # Rim ellipse at top mouth
    c.ellipse(*rot(0, -235), jar_radius(-235), 17, rot=tilt, width=2.6, alpha=0.95)

    # THE ICONIC CRACK running cleanly down the right-front belly of the pitcher!
    crack_local = [(64, -85), (42, -32), (76, 18), (58, 68), (82, 118), (68, 152)]
    crack_pts = [rot(x, y) for x, y in crack_local]
    c.polyline(crack_pts, width=3.8, alpha=0.98, wobble=0.9)
    # Micro hairline branches off main crack
    c.line(*rot(42, -32), *rot(12, -16), width=1.8, alpha=0.9)
    c.line(*rot(76, 18), *rot(112, 34), width=1.8, alpha=0.9)

    # Glistening falling water droplets trickling out from the crack down to the stony ground!
    drip_x, drip_y = rot(82, 118)
    for dy_d in (28, 72, 122, 178):
        dx_d = drip_x + dy_d * 0.08
        py_d = drip_y + dy_d
        drop = [(dx_d, py_d - 12), (dx_d + 8, py_d + 4), (dx_d, py_d + 12), (dx_d - 8, py_d + 4)]
        c.fill_poly(drop, BG)
        c.polyline(drop, width=2.0, alpha=0.94, closed=True)

    # Flowing water trickle pooling on stony ground + blooming wildflowers nourished by the cracked jar!
    ground_y = 955
    c.ground_stipple(cx + 35, ground_y + 18, 285, 58, density=640)
    # Winding moisture streamlet
    c.bezier((drip_x, ground_y - 10), (drip_x + 45, ground_y + 38), (drip_x - 35, ground_y + 85), (drip_x + 65, ground_y + 145), width=2.2, alpha=0.82)
    c.bezier((drip_x + 16, ground_y - 8), (drip_x + 64, ground_y + 36), (drip_x - 16, ground_y + 85), (drip_x + 88, ground_y + 145), width=1.6, alpha=0.68)

    # Delicate blooming wildflowers sprouting along the trail of water!
    for fx, fy, fh in [
        (drip_x + 56, ground_y + 12, 92), (drip_x + 108, ground_y + 36, 78),
        (drip_x - 12, ground_y + 52, 84), (drip_x + 42, ground_y + 78, 70),
        (drip_x + 95, ground_y + 92, 65),
    ]:
        tip_x = fx + c.rng.uniform(-16, 18)
        tip_y = fy - fh
        c.quad((fx, fy), (fx + c.rng.uniform(-12, 12), fy - fh * 0.5), (tip_x, tip_y), width=2.0, alpha=0.9)
        # Small leaves
        c.quad((fx, fy - fh * 0.35), (fx - 18, fy - fh * 0.48), (fx - 26, fy - fh * 0.42), width=1.5, alpha=0.82)
        c.quad((fx, fy - fh * 0.5), (fx + 18, fy - fh * 0.62), (fx + 26, fy - fh * 0.55), width=1.5, alpha=0.82)
        # 5-petal wildflower blossom
        for p in range(5):
            a = p * 2 * math.pi / 5
            pt = (tip_x + 16 * math.cos(a), tip_y + 16 * math.sin(a))
            c.circle((tip_x + pt[0]) * 0.5, (tip_y + pt[1]) * 0.5, 7.0, width=1.5, alpha=0.9)
        c.dot(tip_x, tip_y, radius=3.5, alpha=0.95)
    return c


GENERATORS = {
    "al_bayan_al_khalid": draw_al_bayan_al_khalid,
    "adwa_quraniyya": draw_adwa_quraniyya,
    "khawatir_al_fatiha": draw_khawatir_al_fatiha,
    "nahwa_aqida_sahiha": draw_nahwa_aqida_sahiha,
    "al_radd_ala_shubuhat": draw_al_radd_ala_shubuhat,
    "haqiqat_al_khalq": draw_haqiqat_al_khalq,
    "nafkhat_al_baath": draw_nafkhat_al_baath,
    "tawhidname": draw_tawhidname,
    "taranim_al_ruh": draw_taranim_al_ruh,
    "alwan_wa_zilal": draw_alwan_wa_zilal,
    "sarh_al_ruh": draw_sarh_al_ruh,
    "ishraqat_al_amal": draw_ishraqat_al_amal,
    "al_istiqama": draw_al_istiqama,
    "al_mawazin": draw_al_mawazin,
    "al_mawshur_1": draw_al_mawshur_1,
    "min_al_badhra": draw_min_al_badhra,
    "al_ghuraba": draw_al_ghuraba,
    "kalimat_shahida": draw_kalimat_shahida,
    "mawaqif_zaman_al_mihna": draw_mawaqif_zaman_al_mihna,
    "al_jarra_al_mashrukha": draw_al_jarra_al_mashrukha,
}


def main() -> None:
    total = 0
    for slug, fn in GENERATORS.items():
        canvas = fn()
        sz = canvas.save_book(slug)
        total += sz
        print(f"  [ETCH] {slug:28s} -> {slug}.webp ({sz / 1024:5.1f} KB)")
    all_webps = sorted(OUT_DIR.glob("*.webp"))
    grand_kb = sum(p.stat().st_size for p in all_webps) / 1024.0
    print(f"\nGenerated {len(GENERATORS)} etching covers ({total / 1024:.1f} KB).")
    print(f"TOTAL LIBRARY COVERS: {len(all_webps)}/33 WebP files = {grand_kb:.1f} KB ({grand_kb / 1024:.2f} MB)!")


if __name__ == "__main__":
    main()
