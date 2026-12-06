"""Page fault chart for the poster (reference string 1,2,3,4,1,2,5,1,2,3,4,5)."""
import sys

FAULTS = {          # frames: (FIFO, LRU, OPT)
    1: (12, 12, 12),
    2: (12, 12, 9),
    3: (9, 10, 7),
    4: (10, 8, 6),
}
SERIES = [("FIFO", "#257de0"), ("LRU", "#f47230"), ("OPT", "#00b894")]
LABELLED = {(3, 0), (4, 0), (4, 1), (4, 2)}   # Belady (FIFO 3->4) + 4-frame result

W, H = 520, 300
L, R, T, B = 44, 12, 40, 44
PW, PH = W - L - R, H - T - B
YMAX = 12
BAR, GAP = 26, 2
TEXT, MUTED, GRID = "#1f2937", "#6b7280", "#e5e7eb"


def y(v):
    return T + PH - v / YMAX * PH


def bar(x, v, color):
    top, base, r = y(v), y(0), 4
    return (f'<path d="M{x},{base} V{top + r} Q{x},{top} {x + r},{top} '
            f'H{x + BAR - r} Q{x + BAR},{top} {x + BAR},{top + r} V{base} Z" fill="{color}"/>')


out = [f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" '
       f'font-family="Segoe UI, Arial, sans-serif">']
# legend
lx = L
for name, color in SERIES:
    out.append(f'<rect x="{lx}" y="10" width="12" height="12" rx="3" fill="{color}"/>')
    out.append(f'<text x="{lx + 17}" y="20.5" font-size="13" fill="{TEXT}">{name}</text>')
    lx += 72
# grid + y axis
for v in range(0, YMAX + 1, 3):
    out.append(f'<line x1="{L}" x2="{W - R}" y1="{y(v)}" y2="{y(v)}" stroke="{GRID}" stroke-width="1"/>')
    out.append(f'<text x="{L - 8}" y="{y(v) + 4}" font-size="12" fill="{MUTED}" text-anchor="end">{v}</text>')
# bars
group = PW / len(FAULTS)
for gi, (frames, vals) in enumerate(FAULTS.items()):
    gx = L + gi * group + (group - (3 * BAR + 2 * GAP)) / 2
    for si, v in enumerate(vals):
        x = gx + si * (BAR + GAP)
        out.append(bar(x, v, SERIES[si][1]))
        if (frames, si) in LABELLED:
            out.append(f'<text x="{x + BAR / 2}" y="{y(v) - 6}" font-size="13" font-weight="600" '
                       f'fill="{TEXT}" text-anchor="middle">{v}</text>')
    out.append(f'<text x="{L + gi * group + group / 2}" y="{H - B + 20}" font-size="13" '
               f'fill="{TEXT}" text-anchor="middle">{frames}</text>')
out.append(f'<line x1="{L}" x2="{W - R}" y1="{y(0)}" y2="{y(0)}" stroke="#9ca3af" stroke-width="1"/>')
out.append(f'<text x="{L + PW / 2}" y="{H - 6}" font-size="12" fill="{MUTED}" '
           f'text-anchor="middle">Number of Frames</text>')
out.append(f'<text x="12" y="{T + PH / 2}" font-size="12" fill="{MUTED}" text-anchor="middle" '
           f'transform="rotate(-90 12 {T + PH / 2})">Page Faults</text>')
out.append('</svg>')
open(sys.argv[1], "w", encoding="utf-8").write("\n".join(out))
