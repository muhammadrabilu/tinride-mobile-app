import sys, re, xml.etree.ElementTree as ET
NS='{http://www.w3.org/2000/svg}'
def walk(el, depth, tx=0, ty=0):
    tag = el.tag.replace(NS,'')
    tr = el.get('transform','')
    m = re.match(r'translate\(([-\d.]+)[ ,]+([-\d.]+)\)', tr)
    if m: tx += float(m.group(1)); ty += float(m.group(2))
    if tag in ('defs','filter','linearGradient','radialGradient','clipPath','mask','pattern'): return
    a = el.attrib
    keys = ['x','y','width','height','rx','cx','cy','r','fill','stroke','stroke-width','font-size','font-weight','font-family','opacity','letter-spacing','text-anchor','filter','stroke-dasharray']
    attrs = ' '.join(f'{k}={a[k]}' for k in keys if k in a)
    txt = ''.join(el.itertext()).strip() if tag=='text' else ''
    if tag=='image':
        href = a.get('{http://www.w3.org/1999/xlink}href') or a.get('href','')
        attrs += f' href={href[:40]}… len={len(href)}'
    if tag=='path': attrs += ' d=' + a.get('d','')[:50]
    if tag!='g' or attrs:
        print('  '*depth + f'{tag} [{tx:.0f},{ty:.0f}] {attrs} {repr(txt) if txt else ""}')
    if tag!='text':
        for c in el: walk(c, depth+1, tx, ty)
walk(ET.parse(sys.argv[1]).getroot(), 0)
