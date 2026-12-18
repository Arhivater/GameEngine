"""Reproducible graphics-only patch for the exact published T1 trial JAR."""
import hashlib, io, struct, sys, zipfile
from pathlib import Path
src,dst=map(Path,sys.argv[1:])
assert hashlib.sha256(src.read_bytes()).hexdigest()=="73a8bae84c3ad5d8b1bdb4a2fc788808234fad6d3a8793af9c2c3ef7b5f0aec3", "Unexpected base JAR"
def u2(b,p): return struct.unpack_from(">H",b,p)[0]
def u4(b,p): return struct.unpack_from(">I",b,p)[0]
def cp(b):
    n=u2(b,8); pos=10; i=1; entries={}
    while i<n:
        tag=b[pos]; size={3:4,4:4,5:8,6:8,7:2,8:2,9:4,10:4,11:4,12:4,15:3,16:2,17:4,18:4,19:2,20:2}.get(tag)
        if tag==1: size=u2(b,pos+1)+2
        assert size is not None
        entries[i]=(tag,pos,size);pos+=1+size;i+=2 if tag in (5,6) else 1
    return n,pos,entries
def body_patch(b,method,changes):
    n,end,entries=cp(b)
    def name(i):
        _,p,k=entries[i]; return b[p+3:p+1+k].decode('ascii')
    p=end+6; p+=2+2*u2(b,p)
    for is_method in (False,True):
        count=u2(b,p);p+=2
        for _ in range(count):
            ni=u2(b,p+2);ac=u2(b,p+6);p+=8
            for _ in range(ac):
                ai=u2(b,p);length=u4(b,p+2);p+=6
                if is_method and name(ni)==method and name(ai)=='Code':
                    start=p+8; new=bytearray(b); extra=bytearray()
                    for offset,opcode,old,tag,fmt,value in changes:
                        assert b[start+offset]==opcode and u2(b,start+offset+1)==old
                        struct.pack_into('>H',new,start+offset+1,n)
                        extra+=bytes([tag])+struct.pack(fmt,value)
                        n+=2 if tag in (5,6) else 1
                    struct.pack_into('>H',new,8,n)
                    return bytes(new[:end])+extra+new[end:]
                p+=length
    raise ValueError(method)
def faces(b):
    # Rows are the build's existing front, 3/4 and profile face stamps.
    # No transparent pixels are changed. Keep the eye light warm, not white.
    for a,z in (
      ('.#puubqbuupp#.','.#pubbqbpupp#.'),
      ('.#qk#pq#kppu#.','.#qk#pq#kppu#.'), 
      ('.#qqqqpuubu#..','.#qqbupuubu#..'),
      ('.#uuqpubpqu#..','.#uqk#ubpqu#..'),
    ):
        if a==z: continue
        a,z=a.encode(),z.encode()
        assert len(a)==len(z) and b.count(a)==1,(a,z)
        assert all((c==46)==(d==46) for c,d in zip(a,z))
        b=b.replace(a,z)
    return b
with zipfile.ZipFile(src) as inp,zipfile.ZipFile(dst,'w') as out:
    for info in inp.infolist():
        b=inp.read(info)
        match info.filename:
          case 'GamePackage/FootmanParts.class': b=faces(b)
          case 'GamePackage/FootmanPrototype.class':
            b=body_patch(b,'leg',[(1396,0x13,316,3,'>I',0x826957),(1429,0x13,316,3,'>I',0xA88970)])
          case 'GamePackage/FootmanPose.class':
            # Reduce swing height and early toe roll; support phase and stride unchanged.
            b=body_patch(b,'runFoot',[
                # Match takeoff roll on either side of the planted-to-swing transition.
                (38,0x14,430,6,'>d',0.25),(107,0x14,430,6,'>d',0.25),
                (87,0x14,432,6,'>d',6.6),(90,0x14,434,6,'>d',1.8),
                (110,0x14,105,6,'>d',0.15),(124,0x14,309,6,'>d',0.54)
            ])
        out.writestr(info,b)
