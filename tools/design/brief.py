"""Compact listing of a design: text (baseline, size/weight, colour) and boxes (rect/circle), one per line.
Usage: python3 tools/design/brief.py "docs/design/screens/18 Activity.svg" [ymin] [ymax]"""
import re, sys, xml.etree.ElementTree as ET
NS = '{http://www.w3.org/2000/svg}'
ymin = float(sys.argv[2]) if len(sys.argv) > 2 else -1e9
ymax = float(sys.argv[3]) if len(sys.argv) > 3 else 1e9
def f(v): return float(v) if v not in (None, '') else 0.0
def walk(el, tx, ty, fill):
    tag = el.tag.replace(NS, '')
    if tag in ('defs', 'filter', 'linearGradient', 'radialGradient', 'clipPath', 'mask', 'pattern'): return
    m = re.match(r'translate\(([-\d.]+)[ ,]+([-\d.]+)\)(?: scale\(([\d.]+))?', el.get('transform', ''))
    if m:
        if m.group(3) and float(m.group(3)) < 0.99: return  # icons / art: listed by the icon tools
        tx += float(m.group(1)); ty += float(m.group(2))
    a = el.attrib; fill = a.get('fill', fill)
    if tag == 'text':
        y = ty + f(a.get('y'))
        if ymin <= y <= ymax:
            anchor = {'middle': 'C', 'end': 'E'}.get(a.get('text-anchor'), '')
            ls = a.get('letter-spacing'); ls = f' ls{ls}' if ls else ''
            print(f"T {tx+f(a.get('x')):.1f},{y:.1f}{anchor} {a.get('font-size')}/{a.get('font-weight')} {a.get('fill', fill)}{ls} {''.join(el.itertext()).strip()!r}")
        return
    if tag == 'rect' and a.get('width') not in (None, '390'):
        y = ty + f(a.get('y'))
        if ymin <= y <= ymax:
            st = f" s{a.get('stroke')}/{a.get('stroke-width')}" if a.get('stroke') not in (None, 'none') else ''
            d = ' dash' if a.get('stroke-dasharray') else ''
            print(f"R {tx+f(a.get('x')):.1f},{y:.1f} {f(a.get('width')):.1f}x{f(a.get('height')):.1f} r{a.get('rx', '0')} {a.get('fill', '')}{st}{d}")
    if tag == 'circle':
        y = ty + f(a.get('cy'))
        if ymin <= y <= ymax:
            print(f"C {tx+f(a.get('cx')):.1f},{y:.1f} r{a.get('r')} {a.get('fill', '')}")
    for c in el: walk(c, tx, ty, fill)
walk(ET.parse(sys.argv[1]).getroot(), 0, 0, None)
