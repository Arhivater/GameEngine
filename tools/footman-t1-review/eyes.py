from pathlib import Path
import struct,sys,zipfile
tools=Path(__file__).with_name('base_jar.py').read_text()
exec(tools[tools.index('def u2'):tools.index('def faces')])
src,dst=map(Path,sys.argv[1:])
def edits(b):
 rows=[
  ('.#pubbqbpupp#.',{3:'p',4:'b',5:'q',6:'q',7:'b',8:'p'}),
  ('.#qk#pq#kppu#.',{3:'p',4:'u',5:'q',6:'p',7:'u',8:'q'}),
  ('.#kqqqqqpbu#..',{2:'q'}),
  ('.#uuuqqpbupq#.',{2:'q',3:'p',4:'b',5:'q',6:'p',7:'b',8:'p'}),
  ('..#k#pppbupb#.',{3:'p',4:'u',5:'q',6:'p',7:'u',8:'p'}),
  ('.#qqbupuubu#..',{4:'q',5:'b',6:'b'}),
  ('.#uqk#ubpqu#..',{2:'q',3:'q',4:'p',5:'u',6:'p'}),
 ]
 for old,m in rows:
  p=list(old)
  for col,c in m.items():
   assert p[col]!='.',(old,col)
   p[col]=c
  new=''.join(p)
  assert len(old)==len(new) and b.count(old.encode())==1
  b=b.replace(old.encode(),new.encode())
 return b
with zipfile.ZipFile(src) as inp,zipfile.ZipFile(dst,'w') as out:
 for info in inp.infolist():
  b=inp.read(info)
  if info.filename=='GamePackage/FootmanParts.class':b=edits(b)
  if info.filename=='GamePackage/FootmanPrototype.class':b=body_patch(b,'head',[(101,0x14,468,6,'>d',.48)])
  out.writestr(info,b)
