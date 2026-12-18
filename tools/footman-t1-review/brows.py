from pathlib import Path
import ast,zipfile,sys
source=Path(__file__).with_name('eyes.py').read_text()
original=dict(ast.literal_eval(source[source.index('rows=[')+5:source.index('\n for old,m')].strip()))
def row(s,mods):
 a=list(s)
 for i,c in mods.items():
  assert a[i]!='.'
  a[i]=c
 return ''.join(a)
def update(b):
 edits=[
  ('.#uqkqqqqpuu#.',{3:'b',4:'p',5:'q',6:'q',7:'p',8:'b'}),
  ('.#pubbqbpupp#.',{3:'p',4:'u',5:'q',6:'q',7:'u',8:'p'}),
  ('.#kqqqqqpbu#..',{3:'b',4:'p',5:'q',6:'p',7:'p',8:'b'}),
  ('.#uuuqqpbupq#.',{3:'p',4:'u',5:'q',6:'p',7:'u',8:'p'}),
  ('.#qqbupuubu#..',{4:'b',5:'u',6:'p'}),
 ]
 for old,new in edits:
  current=row(old,original.get(old,{}));target=row(current,new)
  assert len(current)==len(target) and b.count(current.encode())==1,(current,target)
  assert all((c=='.')==(d=='.') for c,d in zip(current,target))
  b=b.replace(current.encode(),target.encode())
 return b
with zipfile.ZipFile(sys.argv[1]) as old,zipfile.ZipFile(sys.argv[2],'w') as new:
 for i in old.infolist():
  b=old.read(i)
  if i.filename=='GamePackage/FootmanParts.class':b=update(b)
  new.writestr(i,b)
