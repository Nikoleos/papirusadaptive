#!/usr/bin/env python3
"""Fail if appfilter.xml or drawable.xml names an icon that does not exist, or a layer is missing."""
import re, sys, collections
from pathlib import Path
import xml.etree.ElementTree as ET

RES = Path(__file__).resolve().parent.parent / 'app/src/main/res'
have = collections.defaultdict(set)
for d in RES.iterdir():
    if d.name.startswith(('drawable', 'mipmap')): have[d.name.split('-')[0]] |= {f.name.split('.')[0] for f in d.iterdir()}
for f in (RES / 'values').glob('*.xml'):
    have['color'] |= {e.get('name') for e in ET.parse(f).iter('color')}
errors = []
for f in RES.glob('*/*.xml'):
    for kind, name in re.findall(r'"@(drawable|mipmap|color)/([^"]+)"', f.read_text()):
        if name not in have[kind]: errors.append(f'{f.name}: @{kind}/{name}')
seen = set(); comps = 0
for f in ('appfilter.xml', 'drawable.xml'):
    for e in ET.parse(RES / 'xml' / f).iter('item'):
        d = e.get('drawable')
        if d not in have['drawable']: errors.append(f'{f}: {d!r}')
        c = e.get('component')
        if f == 'appfilter.xml':
            comps += 1
            if c in seen: errors.append(f'duplicate {c}')
            seen.add(c)
# Launchers only show today's date for activities that also have a <calendar> entry.
root = ET.parse(RES / 'xml/appfilter.xml').getroot()
dated = [e.get('component') for e in root.iter('calendar')]
errors += [f'duplicate calendar {c}' for c, n in collections.Counter(dated).items() if n > 1]
errors += [f'no <calendar> for {e.get("component")}' for e in root.iter('item')
           if e.get('drawable').startswith('logo_calendar_') and e.get('component') not in dated]
errors += [f'missing {p}{d}' for p in {e.get('prefix') for e in root.iter('calendar')} for d in range(1, 32)
           if f'{p}{d}' not in have['drawable']]
by_category = collections.defaultdict(set)
for e in ET.parse(RES / 'xml/drawable.xml').getroot():
    if e.tag == 'category': title = e.get('title')
    elif e.tag == 'item': by_category[title].add(e.get('drawable'))
new = by_category.pop('New', set())
errors += [f'{d}: only in New' for d in new - set().union(*by_category.values())]
print(f'{comps} activities, {len(list((RES / "drawable-anydpi-v26").glob("*.xml")))} adaptive icons')
if errors: sys.exit('\n'.join(errors))
