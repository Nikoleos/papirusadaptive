#!/usr/bin/env python3
"""Add the icons of PapirusDevelopmentTeam/papirus_icons that this pack lacks.

    python tools/import_papirus.py path/to/papirus_icons

Purely additive: an app this pack already themes keeps its icon, and only gains the
activities it was missing. Running it again after an upstream update imports the rest.
"""
import argparse, collections, json, re
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path
from xml.sax.saxutils import quoteattr

import adaptive

RES = Path(__file__).resolve().parent.parent / 'app/src/main/res'
APPFILTER, DRAWABLES = RES / 'xml/appfilter.xml', RES / 'xml/drawable.xml'
COLORS = RES / 'values/papirus_colors.xml'
TITLES = {'apps': 'Apps', 'games': 'Games', 'google': 'Google', 'system': 'System', 'yandex': 'Yandex'}
# A badge crosses the plate's edge: these read better whole, on a plain background.
PLAIN = {'apps_icsimport', 'apps_qrstream', 'apps_root_checker', 'apps_camera_go', 'apps_opera_mini_beta',
         'apps_pixelknot', 'apps_celestia', 'apps_track_and_graph', 'games_beholder'}
RESERVED = {'switch', 'new', 'package', 'default', 'native', 'case', 'class', 'final', 'long', 'short', 'break', 'do'}
ITEM = re.compile(r'<item\s[^>]*?component="ComponentInfo\{([^}]+)\}"[^>]*?drawable="([^"]+)"')


def existing_names():
    return {f.name.split('.')[0] for d in RES.iterdir() if d.name.startswith(('drawable', 'mipmap')) for f in d.iterdir()}


def resource_name(key, taken):
    short = key.split('_', 1)[1]
    if short[0].isdigit(): short = 'a' + short
    return key if short in taken or short in RESERVED else short


def build(job):
    src, key, name = job
    back, fore, _ = adaptive.convert(src, plain=key in PLAIN)
    layers = RES / 'mipmap-xxxhdpi'
    fore.save(layers / f'{name}_foreground.webp', lossless=True, method=4, quality=60)
    if isinstance(back, tuple): ref, color = f'@color/{name}_background', '#%02x%02x%02x' % back
    else:
        back.convert('RGB').save(layers / f'{name}_background.webp', lossless=True, method=4, quality=60)
        ref, color = f'@mipmap/{name}_background', None
    (RES / f'drawable-anydpi-v26/{name}.xml').write_text(f'''<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="{ref}"/>
    <foreground android:drawable="@mipmap/{name}_foreground"/>
</adaptive-icon>
''')
    return name, color


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('papirus', type=Path); args = ap.parse_args()
    data = json.loads((args.papirus / 'data.json').read_text())
    svgs = {f.stem: f for f in sorted((args.papirus / 'src').glob('*.svg'))}
    for k in svgs: data.setdefault(k, [])

    text = APPFILTER.read_text()
    themed = {}
    for c, d in ITEM.findall(re.sub(r'<!--.*?-->', '', text, flags=re.S)): themed.setdefault(c, d)
    packages = collections.defaultdict(collections.Counter)
    for c, d in themed.items(): packages[c.split('/')[0]][d] += 1

    taken = existing_names(); jobs, lines, listed, stats = [], [], collections.defaultdict(list), collections.Counter()
    for key, comps in data.items():
        if key not in svgs: continue
        comps = [c.strip() for c in comps]
        votes = collections.Counter(themed[c] for c in comps if c in themed) \
            or sum((packages[c.split('/')[0]] for c in comps if c.split('/')[0] in packages), collections.Counter())
        short = key.split('_', 1)[1]
        if votes: name = votes.most_common(1)[0][0]
        elif comps and short in taken and (RES / f'drawable-anydpi-v26/{short}.xml').exists() and not any(j[2] == short for j in jobs): name = short
        elif key in taken: continue
        else:
            name = resource_name(key, taken); taken.add(name)
            jobs.append((svgs[key], key, name)); listed[TITLES[key.split('_')[0]]].append(name); stats['new icons'] += 1
        for c in comps:
            if c in themed: continue
            themed[c] = name; stats['new activities'] += 1
            lines.append(f'    <item component={quoteattr("ComponentInfo{" + c + "}")} drawable="{name}" />\n')
    if not jobs and not lines: print('Nothing to import.'); return

    with ProcessPoolExecutor() as ex: colors = dict(ex.map(build, jobs, chunksize=8))
    old = COLORS.read_text() if COLORS.exists() else '<?xml version="1.0" encoding="utf-8"?>\n<resources>\n</resources>\n'
    new = ''.join(f'    <color name="{n}_background">{c}</color>\n' for n, c in sorted(colors.items()) if c)
    COLORS.write_text(old.replace('</resources>', new + '</resources>'))

    head, tail = text.rsplit('</resources>', 1)
    APPFILTER.write_text(head.rstrip() + '\n\n    <!-- Imported from papirus_icons -->\n' + ''.join(lines) + '</resources>' + tail)

    dr = DRAWABLES.read_text()
    for title, names in listed.items():
        block = ''.join(f'    <item drawable="{n}" />\n' for n in sorted(names))
        tag = f'<category title="{title}" />\n'
        if tag in dr: dr = dr.replace(tag, tag + block)
        else: dr = dr.replace('</resources>', f'\n    {tag}{block}</resources>')
    DRAWABLES.write_text(dr)
    print(dict(stats))


if __name__ == '__main__': main()
