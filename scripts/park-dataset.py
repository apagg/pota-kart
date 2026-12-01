#!/usr/bin/env python3
"""Validated, content-addressed park datasets. No executable content is published."""
import argparse, datetime, gzip, hashlib, importlib.util, json, math, re, subprocess
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
REQUIRED={'pota-NO.json','pota-SE.json',*(f'geometries/{cc}-{kind}.{ext}' for cc in ['NO','SE'] for kind,ext in [('index','json'),('overview','geojson')])}
PROTECTED=['data/coastal','data/hvaler']
def digest(data):return hashlib.sha256(data).hexdigest()
def files(root):return sorted(p for p in (root/'data').rglob('*') if p.is_file() and p.suffix in ('.json','.geojson'))
def validate_catalog(rows,cc):
 if not isinstance(rows,list) or not rows:raise ValueError('Empty catalogue '+cc)
 refs=set()
 for p in rows:
  ref=p.get('reference','')
  if not re.fullmatch(cc+r'-\d{4,}',ref) or ref in refs or not isinstance(p.get('name'),str) or not p['name'].strip():raise ValueError('Invalid/duplicate park '+ref)
  refs.add(ref)
  for key,limit in [('latitude',90),('longitude',180)]:
   x=float(p[key])
   if not math.isfinite(x) or abs(x)>limit:raise ValueError('Invalid park coordinate '+ref)
 return refs

def validate(root):
 catalogs={cc:validate_catalog(json.loads((root/f'data/pota-{cc}.json').read_text()),cc) for cc in ['NO','SE']}
 spec=importlib.util.spec_from_file_location('dataset_geometry',root/'scripts/update-geometries.py');g=importlib.util.module_from_spec(spec);spec.loader.exec_module(g)
 for cc in ['NO','SE']:
  base=root/'data/geometries';idx=json.loads((base/f'{cc}-index.json').read_text());ov=json.loads((base/f'{cc}-overview.geojson').read_text())
  if idx.get('schemaVersion')!=1 or idx.get('country')!=cc or ov.get('type')!='FeatureCollection':raise ValueError('Invalid atlas metadata')
  if {f['properties']['reference'] for f in ov['features']}!=set(idx['parks']):raise ValueError('Overview/index mismatch')
  if not set(idx['parks'])<=catalogs[cc]:raise ValueError('Boundary without catalogue entry')
  shards={}
  for ref,m in idx['parks'].items():
   name=m['shard']
   if not re.fullmatch(cc+r'-\d{3,}\.json',name):raise ValueError('Invalid shard path')
   if name not in shards:shards[name]=json.loads((base/name).read_text())
   r=shards[name][ref]
   if not g.valid(r.get('geometry')) or m['bbox']!=g.bounds(r['geometry']):raise ValueError('Invalid boundary '+ref)
  for f in ov['features']:
   if not g.valid(f.get('geometry')):raise ValueError('Invalid overview')
 return catalogs

def build(root=ROOT,output=None):
 validate(root);output=output or root/'park-data';objects=output/'objects';objects.mkdir(parents=True,exist_ok=True);entries={}
 for p in files(root):
  relative=p.relative_to(root/'data').as_posix()
  if not re.fullmatch(r'(?:pota-(?:NO|SE)\.json|(?:geometries|coastal|hvaler|kulturminner)/[A-Za-z0-9_-]+\.(?:json|geojson))',relative):raise ValueError('Unsupported dataset path')
  raw=p.read_bytes();json.loads(raw);sha=digest(raw);blob=gzip.compress(raw,compresslevel=6,mtime=0)
  if len(raw)>64*1024*1024:raise ValueError('Dataset file too large')
  target=objects/(sha+'.gz')
  if not target.exists():target.write_bytes(blob)
  else:blob=target.read_bytes()
  entries[p.relative_to(root/'data').as_posix()]={'sha256':sha,'size':len(raw),'compressedSize':len(blob)}
 if not REQUIRED<=entries.keys():raise ValueError('Missing mandatory files')
 version=digest(''.join(path+'\t'+m['sha256']+'\t'+str(m['size'])+'\n' for path,m in sorted(entries.items())).encode())
 manifest=dict(schemaVersion=1,version=version,publishedAt=datetime.datetime.now(datetime.timezone.utc).isoformat(),files=entries)
 # Keep the timestamp stable if all data bytes are unchanged.
 old=output/'manifest.json'
 if old.exists() and json.loads(old.read_text()).get('version')==version:return json.loads(old.read_text())
 old.write_text(json.dumps(manifest,ensure_ascii=False,separators=(',',':'))+'\n');return manifest

def refresh(root=ROOT):
 import urllib.request
 old={cc:json.loads((root/f'data/pota-{cc}.json').read_text()) for cc in ['NO','SE']}
 prior={cc:set(json.loads((root/f'data/geometries/{cc}-index.json').read_text())['parks']) for cc in ['NO','SE']}
 protected={p.relative_to(root):p.read_bytes() for folder in PROTECTED for p in (root/folder).rglob('*') if p.is_file()}
 for cc in ['NO','SE']:
  raw=urllib.request.urlopen('https://api.pota.app/program/parks/'+cc,timeout=60).read();rows=json.loads(raw);refs=validate_catalog(rows,cc)
  if len(refs)<len(old[cc])*.95:raise ValueError('Unexpected catalogue loss: '+cc)
  (root/f'data/pota-{cc}.json').write_bytes(raw)
 # Refresh official geometries; the importer retains last verified copies on source failure.
 subprocess.run(['python3','scripts/update-geometries.py'],cwd=root,check=True,timeout=2700)
 if any((root/path).read_bytes()!=data for path,data in protected.items()):raise ValueError('Protected trails changed')
 for cc in ['NO','SE']:
  remaining=validate_catalog(json.loads((root/f'data/pota-{cc}.json').read_text()),cc)
  updated=set(json.loads((root/f'data/geometries/{cc}-index.json').read_text())['parks'])
  if (prior[cc]&remaining)-updated:raise ValueError('Previously verified boundaries lost')
 validate(root)

if __name__=='__main__':
 p=argparse.ArgumentParser();p.add_argument('--refresh',action='store_true');p.add_argument('--output',type=Path);args=p.parse_args()
 if args.refresh:refresh()
 m=build(output=args.output);print(json.dumps(dict(version=m['version'],files=len(m['files']),bytes=sum(x['size'] for x in m['files'].values()))))
