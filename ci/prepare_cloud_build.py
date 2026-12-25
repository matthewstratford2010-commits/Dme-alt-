"""Ephemeral CI preparation. No private signing keys. Retain all original modules."""
from pathlib import Path
import csv, io, re, urllib.request
for module, base, label, entry in [
    ('phone','com.dme.aviation.phone','DME Aviation Phone','com.dme.aviation.phone.Main'),
    ('watch','com.dme.aviation','DME Aviation','com.dme.aviation.Main')]:
    module_path=Path(module)
    gradle=module_path/'build.gradle'
    s=gradle.read_text()
    expected=f"applicationId '{base}'"
    if expected not in s: raise RuntimeError(f'Unexpected package in {module}')
    gradle.write_text(s.replace(expected,f"applicationId '{base}.cloudtest'"))
    manifest=module_path/'src/main/AndroidManifest.xml'
    s=manifest.read_text()
    manifest.write_text(s.replace('android:name=".Main"',f'android:name="{entry}"').replace(f'android:label="{label}"','android:label="DME V5.24 Cloud Test"'))
    (module_path/'src/main/assets').mkdir(exist_ok=True)
def fetch(name):
    with urllib.request.urlopen(f'https://ourairports.com/data/{name}.csv',timeout=90) as r:
        return list(csv.DictReader(io.StringIO(r.read().decode('utf-8-sig'))))
def clean(s): return str(s or '').replace('\t',' ').replace('\r',' ').replace('\n',' ')
def write(name,rows):
    data=''.join('\t'.join(map(clean,row))+'\n' for row in rows)
    for module in ('phone','watch'):
        (Path(module)/'src/main/assets'/name).write_text(data,encoding='utf-8')
    print(name, len(rows), 'rows')
def icao(a):
    s=a.get('icao_code') or a.get('gps_code') or a.get('ident')
    return s if s and re.fullmatch('[A-Z]{4}',s) and a.get('type')!='closed' else ''
try:
    airports=fetch('airports')
    amap={a['ident']:icao(a) for a in airports if icao(a)}
    write('nav-airports.tsv',[(icao(a),a['latitude_deg'],a['longitude_deg']) for a in airports if icao(a) and a.get('continent')=='EU' and a.get('latitude_deg') and a.get('longitude_deg')])
    runways=fetch('runways')
    rows=[]
    for r in runways:
        apt=amap.get(r.get('airport_ident'))
        if not apt or r.get('closed')=='1':continue
        for e in ('le','he'):
            v=[r.get(e+'_'+k,'') for k in ('ident','latitude_deg','longitude_deg','elevation_ft','heading_degT','displaced_threshold_ft')]
            if all(v[:5]): rows.append((apt,*v))
    write('nav-runways.tsv',rows)
except Exception as e: print('::warning::Airport/runway catalogue unavailable:',e)
try:
    aids=fetch('navaids')
    common=lambda a:(a['id'],a['ident'],a['name'],a['iso_country'],a['latitude_deg'],a['longitude_deg'])
    ok=lambda a:all(a.get(k) for k in ('id','ident','latitude_deg','longitude_deg'))
    write('nav-ndb.tsv',[common(a) for a in aids if ok(a) and a.get('type') in ('NDB','NDB-DME')])
    write('nav-vor.tsv',[(*common(a),a['type'],a['frequency_khz']) for a in aids if ok(a) and a.get('type') in ('VOR','VOR-DME','VORTAC')])
except Exception as e: print('::warning::Navaid catalogue unavailable:',e)
