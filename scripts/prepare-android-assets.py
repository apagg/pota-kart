"""Package the same checked-out web version/data for HTTPS WebViewAssetLoader.
Generated files stay in Android's ignored build directory. Basemap tiles stay online.
"""
from pathlib import Path
import concurrent.futures, hashlib, re, shutil, urllib.request, importlib.util, json, tempfile
ROOT = Path(__file__).resolve().parents[1]
BUILD = ROOT / 'android-prototype/app/build'
DEST = BUILD / 'generated/map-assets/web'
VENDOR = BUILD / 'vendor-cache'
LIBS = {
    'leaflet.js': ('https://unpkg.com/leaflet@1.9.4/dist/leaflet.js','db49d009c841f5ca34a888c96511ae936fd9f5533e90d8b2c4d57596f4e5641a'),
    'leaflet.css': ('https://unpkg.com/leaflet@1.9.4/dist/leaflet.css','a7837102824184820dfa198d1ebcd109ff6d0ff9a2672a074b9a1b4d147d04c6'),
    'turf.min.js': ('https://cdn.jsdelivr.net/npm/@turf/turf@6.5.0/turf.min.js','d00f3e8ff8a8f9c103dad61c2fd4bb58143e1404aadfdf09e29b6db1a2de0a3f'),
    'polygon-clipping.umd.min.js': ('https://cdn.jsdelivr.net/npm/polygon-clipping@0.15.7/dist/polygon-clipping.umd.min.js','7f8619e84a86ce8dd400c9b50430e9c8cf8f26027b19eeb479f109f5c1a9d688'),
}

LIBS.update({
    'images/layers.png': ('https://unpkg.com/leaflet@1.9.4/dist/images/layers.png','1dbbe9d028e292f36fcba8f8b3a28d5e8932754fc2215b9ac69e4cdecf5107c6'),
    'images/layers-2x.png': ('https://unpkg.com/leaflet@1.9.4/dist/images/layers-2x.png','066daca850d8ffbef007af00b06eac0015728dee279c51f3cb6c716df7c42edf'),
    'images/marker-icon.png': ('https://unpkg.com/leaflet@1.9.4/dist/images/marker-icon.png','574c3a5cca85f4114085b6841596d62f00d7c892c7b03f28cbfa301deb1dc437'),
    'images/marker-icon-2x.png': ('https://unpkg.com/leaflet@1.9.4/dist/images/marker-icon-2x.png','00179c4c1ee830d3a108412ae0d294f55776cfeb085c60129a39aa6fc4ae2528'),
    'images/marker-shadow.png': ('https://unpkg.com/leaflet@1.9.4/dist/images/marker-shadow.png','264f5c640339f042dd729062cfc04c17f8ea0f29882b538e3848ed8f10edb4da'),
})

def vendor(entry):
    name,(url,digest)=entry
    file=VENDOR/name
    if not file.exists() or hashlib.sha256(file.read_bytes()).hexdigest()!=digest:
        data=urllib.request.urlopen(url,timeout=60).read()
        if hashlib.sha256(data).hexdigest()!=digest:raise ValueError('Vendor checksum mismatch: '+name)
        file.parent.mkdir(parents=True,exist_ok=True);file.write_bytes(data)
    target=DEST/'vendor'/name;target.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(file,target)

def main():
    if DEST.exists():shutil.rmtree(DEST)
    DEST.mkdir(parents=True)
    for pattern in ['*.js','*.css','index.html','manifest.webmanifest']:
        for file in ROOT.glob(pattern):shutil.copyfile(file,DEST/file.name)
    for file in (ROOT/'data').rglob('*'):
        if file.is_file() and file.suffix in ('.json','.geojson'):
            to=DEST/file.relative_to(ROOT);to.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(file,to)
    with concurrent.futures.ThreadPoolExecutor(max_workers=5) as pool:list(pool.map(vendor,LIBS.items()))
    version=(ROOT/'VERSION').read_text().strip()
    replacements={url:'vendor/'+name for name,(url,_) in LIBS.items()}
    for name in ['index.html','overlap-worker.js']:
        file=DEST/name;s=file.read_text()
        for url,local in replacements.items():s=s.replace(url,local)
        if name=='index.html':s=s.replace('</body>',f'<script src="android-tracks.js?v={version}"></script>\n</body>')
        file.write_text(s)
    shutil.copyfile(ROOT/'android-prototype/map-overlay.js',DEST/'android-tracks.js')
    spec=importlib.util.spec_from_file_location('park_dataset',ROOT/'scripts/park-dataset.py')
    dataset=importlib.util.module_from_spec(spec);spec.loader.exec_module(dataset)
    with tempfile.TemporaryDirectory() as tmp:
        manifest=dataset.build(ROOT,Path(tmp))
    (DEST/'bundled-dataset.json').write_text(json.dumps(manifest,separators=(',',':')))
    version=(ROOT/'VERSION').read_text().strip()
    assert re.fullmatch(r'\d+\.\d+\.\d+',version)
    assert ('POTA Kart '+version) in (DEST/'index.html').read_text()
    assert 'https://cdn.jsdelivr.net' not in (DEST/'overlap-worker.js').read_text()
    print('Packaged POTA Kart '+version+' with local park data and verified libraries')
if __name__=='__main__':main()
