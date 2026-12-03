import re, glob, json, sys
pat = re.compile(r'<g transform="translate\(([-\d.]+) ([-\d.]+)\) scale\(([\d.]+) [\d.]+\)" fill="([^"]*)" stroke="([^"]*)" stroke-width="([\d.]+)" stroke-linecap="(\w+)" stroke-linejoin="(\w+)">(.*?)</g>', re.S)
icons = {}  # key -> info
for f in sorted(glob.glob('*.svg')):
    s = open(f).read()
    for m in pat.finditer(s):
        x, y, sc, fill, stroke, sw, cap, join, inner = m.groups()
        if '<g' in inner or '<text' in inner or '<image' in inner: continue
        kids = re.findall(r'<(?:path|circle|rect|line|polyline|polygon|ellipse)\b[^>]*?/?>', inner)
        if not kids: continue
        norm = [re.sub(r'\s(fill|stroke|stroke-width|stroke-linecap|stroke-linejoin|opacity)="[^"]*"', '', k) for k in kids]
        # skip big drawings (vehicle art) — icons live on a 24 grid
        if float(sc) < 0.45: continue
        key = ''.join(norm)
        info = icons.setdefault(key, {"kids": norm, "raw": kids, "gfill": fill, "gstroke": stroke, "filled": fill != "none", "sw": sw, "cap": cap, "join": join, "uses": []})
        info["uses"].append(f"{f}@{x},{y}x{sc}")
keys = list(icons)
json.dump([icons[k] for k in keys], open(sys.argv[1], 'w'), indent=1)
# contact sheet
cells = []
for i, k in enumerate(keys):
    ic = icons[k]; cx = (i % 10) * 60; cy = (i // 10) * 70
    style = f'fill="#111" stroke="none"' if ic["filled"] else f'fill="none" stroke="#111" stroke-width="{ic["sw"]}" stroke-linecap="{ic["cap"]}" stroke-linejoin="{ic["join"]}"'
    cells.append(f'<g transform="translate({cx+18} {cy+8}) scale(1)" {style}>{"".join(ic["kids"])}</g><text x="{cx+30}" y="{cy+50}" font-size="11" text-anchor="middle" font-family="Plus Jakarta Sans" font-weight="800">{i}</text>')
rows = (len(keys) + 9) // 10
open(sys.argv[2], 'w').write(f'<svg xmlns="http://www.w3.org/2000/svg" width="390" height="{rows*70*390/600:.0f}" viewBox="0 0 600 {rows*70}"><rect width="600" height="{rows*70}" fill="#fff"/>{"".join(cells)}</svg>')
print(len(keys), "icons")
