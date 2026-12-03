import json, re, sys
ic = json.load(open(sys.argv[1]))
art = {60: 'TravelBus'}
names = {
 0:'ArrowRight',1:'Moon',2:'Globe',3:'Back',4:'Sms',5:'WhatsApp',6:'Refresh',8:'BackBold',9:'SwapVertical',10:'Search',
 11:'Bus',12:'Shield',13:'Home',14:'Ticket',15:'BusFilled',16:'Help',17:'User',18:'Upload',19:'Crown',20:'Star',21:'Calendar',
 22:'Clock',23:'Wheel',24:'Close',25:'Snow',26:'Wifi',27:'Plug',28:'Bag',29:'Pin',30:'Phone',31:'Cash',32:'Plus',33:'Qr',
 34:'ChevronRight',35:'Bolt',36:'Bell',37:'Scan',38:'Trend',39:'Send',40:'Users',41:'Lock',42:'Chart',43:'Route',45:'File',
 46:'List',47:'ClockSmall',48:'PinBold',49:'MoonHome',50:'GlobeHome',51:'SearchBold',52:'Box',53:'SwapHorizontal',54:'ClockBold',
 55:'BagBold',56:'ClockRecent',58:'HomeFilled',59:'Receipt',60:'BusNav',61:'HelpNav',62:'UserNav',63:'Briefcase',64:'Church',
 65:'Mosque',66:'PinPlaces',67:'BackMap',69:'CashBook',71:'Camera',76:'Chat',77:'PhoneBold',78:'Share',79:'Timer',80:'ScanBold',
 81:'BackChat',86:'CameraProfile',87:'HomeNav',91:'UserFilled',93:'Clip',96:'Check',98:'Warning',100:'Flame',102:'ReceiptNav',
 103:'Card',104:'ChatNav',106:'TurnRight',
}
num = r'[-\d.]+'
def attrs(t): return dict(re.findall(r'([\w-]+)="([^"]*)"', t))
def f(v): return float(v)
def to_d(tag):
    kind = re.match(r'<(\w+)', tag).group(1); a = attrs(tag)
    if kind == 'path': return normalize(a['d'])
    if kind == 'circle':
        cx, cy, r = f(a['cx']), f(a['cy']), f(a['r'])
        return f"M{cx-r} {cy}a{r} {r} 0 1 0 {2*r} 0a{r} {r} 0 1 0 {-2*r} 0Z"
    if kind == 'ellipse':
        cx, cy, rx, ry = f(a['cx']), f(a['cy']), f(a['rx']), f(a['ry'])
        return f"M{cx-rx} {cy}a{rx} {ry} 0 1 0 {2*rx} 0a{rx} {ry} 0 1 0 {-2*rx} 0Z"
    if kind == 'rect':
        x, y, w, h = f(a.get('x', 0)), f(a.get('y', 0)), f(a['width']), f(a['height'])
        r = min(f(a.get('rx', a.get('ry', 0))), w/2, h/2)
        if r == 0: return f"M{x} {y}h{w}v{h}h{-w}Z"
        return (f"M{x+r} {y}h{w-2*r}a{r} {r} 0 0 1 {r} {r}v{h-2*r}a{r} {r} 0 0 1 {-r} {r}h{-(w-2*r)}"
                f"a{r} {r} 0 0 1 {-r} {-r}v{-(h-2*r)}a{r} {r} 0 0 1 {r} {-r}Z")
    if kind == 'line': return f"M{a['x1']} {a['y1']}L{a['x2']} {a['y2']}"
    if kind in ('polyline', 'polygon'):
        pts = re.findall(num, a['points']); xy = list(zip(pts[0::2], pts[1::2]))
        return 'M' + 'L'.join(f"{x} {y}" for x, y in xy) + ('Z' if kind == 'polygon' else '')
    raise Exception(kind)


def normalize(d):
    """Rewrite SVG path data with explicit separators; arc flags (single 0/1) may be written run together."""
    out = []; i = 0; cmd = None; n = len(d)
    counts = {'m':2,'l':2,'h':1,'v':1,'c':6,'s':4,'q':4,'t':2,'a':7,'z':0}
    def skip():
        nonlocal i
        while i < n and d[i] in ' ,\t\n': i += 1
    def number():
        nonlocal i
        skip(); j = i
        if i < n and d[i] in '+-': i += 1
        seen_dot = False
        while i < n and (d[i].isdigit() or (d[i] == '.' and not seen_dot)):
            if d[i] == '.': seen_dot = True
            i += 1
        if i < n and d[i] in 'eE':
            i += 1
            if i < n and d[i] in '+-': i += 1
            while i < n and d[i].isdigit(): i += 1
        return d[j:i]
    def flag():
        nonlocal i
        skip(); c = d[i]; i += 1; return c
    while True:
        skip()
        if i >= n: break
        if d[i].isalpha():
            cmd = d[i]; i += 1
            if cmd in 'zZ':
                out.append(cmd); continue
        out.append(cmd)
        k = counts[cmd.lower()]
        vals = []
        for idx in range(k):
            vals.append(flag() if cmd.lower() == 'a' and idx in (3, 4) else number())
        out.append(' '.join(vals))
        if cmd == 'm': cmd = 'l'
        elif cmd == 'M': cmd = 'L'
    return ' '.join(out)

src = open(sys.argv[2]).read() if False else None
out = ['package com.tinride.shared.ui.icon', '',
 'import androidx.compose.ui.graphics.Color', 'import androidx.compose.ui.graphics.SolidColor',
 'import androidx.compose.ui.graphics.StrokeCap', 'import androidx.compose.ui.graphics.StrokeJoin',
 'import androidx.compose.ui.graphics.vector.ImageVector', 'import androidx.compose.ui.graphics.vector.addPathNodes',
 'import androidx.compose.ui.unit.dp', '',
 '// GENERATED from docs/design/screens/*.svg by extracting each design\'s icon groups (24 × 24 grid).',
 '// Each icon keeps the stroke width, caps and joins it has in the design that uses it. Draw with TinIcon(),',
 '// which tints it. Regenerate rather than hand-editing.',
 '',
 '/** One part of an icon: path data, filled or stroked; colours only for multi-coloured art (else tinted). */',
 'private class Part(val d: String, val filled: Boolean, val fill: Color = Color.Black, val stroke: Color? = null, val width: Float = 0f)',
 '',
 'private fun icon(name: String, stroke: Float, cap: StrokeCap, join: StrokeJoin, vararg parts: Part, grid: Float = 24f): ImageVector =',
 '    ImageVector.Builder(name = name, defaultWidth = grid.dp, defaultHeight = grid.dp, viewportWidth = grid, viewportHeight = grid)',
 '        .apply {',
 '            parts.forEach { p ->',
 '                if (p.stroke != null) addPath(',
 '                    pathData = addPathNodes(p.d), fill = SolidColor(p.fill), stroke = SolidColor(p.stroke),',
 '                    strokeLineWidth = p.width, strokeLineCap = cap, strokeLineJoin = join,',
 '                )',
 '                else if (p.filled) addPath(pathData = addPathNodes(p.d), fill = SolidColor(p.fill))',
 '                else addPath(',
 '                    pathData = addPathNodes(p.d),',
 '                    stroke = SolidColor(Color.Black),',
 '                    strokeLineWidth = stroke,',
 '                    strokeLineCap = cap,',
 '                    strokeLineJoin = join,',
 '                )',
 '            }',
 '        }.build()',
 '',
 '/** The designs\' icon set. Names say what the icon shows; variants (Bold, Nav, ...) differ in stroke or shape. */',
 'object TinIcons {']
caps = {'r':'StrokeCap.Round','b':'StrokeCap.Butt','s':'StrokeCap.Square'}
joins = {'r':'StrokeJoin.Round','m':'StrokeJoin.Miter','b':'StrokeJoin.Bevel'}
for i, name in sorted(names.items(), key=lambda x: x[1]):
    x = ic[i]; parts = []
    for k in x['kids']:
        a = attrs(k); filled = x['filled']
        kf = a.get('fill'); ks = a.get('stroke')
        if kf and kf != 'none' and (ks in (None, 'none')): filled = True
        if kf == 'none': filled = False
        parts.append(f'Part("{to_d(k)}", {str(filled).lower()})')
    cap = caps[x['cap'][0]]; join = joins[x['join'][0]]
    out.append(f'    val {name}: ImageVector by lazy {{')
    out.append(f'        icon("{name}", {x["sw"]}f, {cap}, {join},')
    for p in parts: out.append(f'            {p},')
    out.append('        )')
    out.append('    }')
out.append('}')
out.append('')
out.append('/** Multi-coloured pieces from the designs, drawn as they are (use Image, not Icon, so they keep their colours). */')
out.append('object TinArt {')
def col(c):
    c = c.lstrip('#').upper()
    return f'Color(0xFF{c})'
for i, name in art.items():
    x = ic[i]; parts = []; mx = 0
    for k in x['raw']:
        a = attrs(k)
        d = to_d(k)
        mx = max([mx] + [abs(float(n)) for n in re.findall(num, d)])
        fill = a.get('fill', x['gfill']); stroke = a.get('stroke', x['gstroke'])
        sw = a.get('stroke-width', x['sw'])
        fc = col(fill) if fill and fill != 'none' else 'Color.Transparent'
        if stroke and stroke != 'none':
            parts.append(f'Part("{d}", true, {fc}, {col(stroke)}, {sw}f)')
        else:
            parts.append(f'Part("{d}", true, {fc})')
    grid = 40 if mx > 26 else 24
    out.append(f'    val {name}: ImageVector by lazy {{')
    out.append(f'        icon("{name}", {x["sw"]}f, StrokeCap.Round, StrokeJoin.Round,')
    for p in parts: out.append(f'            {p},')
    out.append(f'            grid = {grid}f,')
    out.append('        )')
    out.append('    }')
out.append('}')
open(sys.argv[3], 'w').write('\n'.join(out) + '\n')
print(len(names), 'icons written')
