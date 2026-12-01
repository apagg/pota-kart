import importlib.util,json,tempfile,unittest,shutil,gzip
from pathlib import Path
from unittest.mock import patch
ROOT=Path(__file__).resolve().parents[1]
spec=importlib.util.spec_from_file_location('dataset',ROOT/'scripts/park-dataset.py');d=importlib.util.module_from_spec(spec);spec.loader.exec_module(d)
class DatasetTests(unittest.TestCase):
 def setUp(self):
  self.tmp=tempfile.TemporaryDirectory();self.root=Path(self.tmp.name);(self.root/'scripts').mkdir();shutil.copy(ROOT/'scripts/update-geometries.py',self.root/'scripts')
  self.data=self.root/'data';(self.data/'geometries').mkdir(parents=True);(self.data/'coastal').mkdir();(self.data/'hvaler').mkdir()
  (self.data/'coastal/custom.geojson').write_text('{"protected":true}');(self.data/'hvaler/custom.geojson').write_text('{"edited":true}')
  self.poly={'type':'Polygon','coordinates':[[[10,59],[11,59],[11,60],[10,59]]]}
  for cc in ['NO','SE']:
   ref=cc+'-0001';self.put('pota-'+cc+'.json',[dict(reference=ref,name='Fixture',latitude=59.1,longitude=10.1)])
   self.put('geometries/'+cc+'-000.json',{ref:dict(geometry=self.poly,name='Fixture')})
   self.put('geometries/'+cc+'-index.json',dict(schemaVersion=1,country=cc,parks={ref:dict(shard=cc+'-000.json',bbox=[10,59,11,60])}))
   self.put('geometries/'+cc+'-overview.geojson',dict(type='FeatureCollection',features=[dict(type='Feature',properties=dict(reference=ref),geometry=self.poly)]))
 def put(self,path,value):(self.data/path).write_text(json.dumps(value))
 def tearDown(self):self.tmp.cleanup()
 def test_consistent_snapshot_and_reuse(self):
  a=d.build(self.root);b=d.build(self.root);self.assertEqual(a,b)
  for path,m in a['files'].items():self.assertEqual(gzip.decompress((self.root/'park-data/objects'/(m['sha256']+'.gz')).read_bytes()),(self.data/path).read_bytes())
  rows=json.loads((self.data/'pota-NO.json').read_text());rows[0]['name']='Updated';self.put('pota-NO.json',rows)
  c=d.build(self.root);self.assertNotEqual(a['version'],c['version']);self.assertEqual([p for p in a['files'] if a['files'][p]!=c['files'][p]],['pota-NO.json'])
 def test_invalid_catalog_never_publishes(self):
  old=d.build(self.root);p=self.root/'park-data/manifest.json';raw=p.read_bytes()
  for rows in [[],[dict(reference='NO-0001',name='x',latitude=200,longitude=10)],[dict(reference='SE-0001',name='x',latitude=59,longitude=10)]]:
   self.put('pota-NO.json',rows)
   with self.assertRaises(ValueError):d.build(self.root)
   self.assertEqual(p.read_bytes(),raw)
 def test_boundary_index_and_path_validation(self):
  self.put('geometries/NO-index.json',dict(schemaVersion=1,country='NO',parks={'NO-0001':dict(shard='../escape.json',bbox=[10,59,11,60])}))
  with self.assertRaises(ValueError):d.build(self.root)
 def test_failure_during_refresh_keeps_published_manifest(self):
  d.build(self.root);path=self.root/'park-data/manifest.json';raw=path.read_bytes()
  with patch('urllib.request.urlopen',side_effect=OSError('offline')):
   with self.assertRaises(OSError):d.refresh(self.root)
  self.assertEqual(raw,path.read_bytes())
 def test_protected_routes_cannot_be_overwritten(self):
  class Reply:
   def __init__(self,raw):self.raw=raw
   def read(self):return self.raw
  def reply(url,**kw):return Reply((self.data/('pota-NO.json' if url.endswith('NO') else 'pota-SE.json')).read_bytes())
  def overwrite(*a,**kw):(self.data/'coastal/custom.geojson').write_text('{}')
  with patch('urllib.request.urlopen',side_effect=reply),patch.object(d.subprocess,'run',side_effect=overwrite):
   with self.assertRaisesRegex(ValueError,'Protected'):d.refresh(self.root)
if __name__=='__main__':unittest.main()
