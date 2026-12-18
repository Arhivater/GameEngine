import java.nio.file.*;
import jdk.internal.org.objectweb.asm.*;
import jdk.internal.org.objectweb.asm.tree.*;
import static jdk.internal.org.objectweb.asm.Opcodes.*;
final class AttachBoot{
 static String pose="GamePackage/FootmanPose", proto="GamePackage/FootmanPrototype";
 static ClassNode read(Path p)throws Exception{var n=new ClassNode();new ClassReader(Files.readAllBytes(p)).accept(n,0);return n;}
 static void write(Path p,ClassNode n)throws Exception{var w=new ClassWriter(ClassWriter.COMPUTE_FRAMES|ClassWriter.COMPUTE_MAXS);n.accept(w);Files.write(p,w.toByteArray());}
 public static void main(String[] args)throws Exception{
  var root=Path.of(args[0]);var p=root.resolve(pose+".class");var n=read(p);
  n.fields.add(new FieldNode(ACC_FINAL,"runBoot","Z",null,null));
  var c=n.methods.stream().filter(m->m.name.equals("<init>")&&m.desc.equals("(L"+pose+"$Clip;IID)V")).findFirst().orElseThrow();
  for(var x:c.instructions.toArray())if(x instanceof VarInsnNode v && v.getOpcode()==ISTORE && v.var==6){
   var i=new InsnList();i.add(new VarInsnNode(ALOAD,0));i.add(new VarInsnNode(ILOAD,6));i.add(new FieldInsnNode(PUTFIELD,pose,"runBoot","Z"));c.instructions.insert(x,i);break;
  }write(p,n);
  p=root.resolve(proto+".class");n=read(p);
  var m=n.methods.stream().filter(v->v.name.equals("leg")).findFirst().orElseThrow();
  int disposes=0;
  int clip=m.maxLocals++;
  var points=m.instructions.toArray();
  for(var x:points)if(x instanceof MethodInsnNode v && v.owner.equals("java/awt/Graphics2D")&&v.name.equals("dispose")&&++disposes==2){
    var i=new InsnList();var noTrim=new LabelNode();
    i.add(new InsnNode(ACONST_NULL));i.add(new VarInsnNode(ASTORE,clip));
    i.add(new VarInsnNode(ALOAD,0));i.add(new FieldInsnNode(GETFIELD,proto,"pose","L"+pose+";"));
    i.add(new FieldInsnNode(GETFIELD,pose,"runBoot","Z"));i.add(new JumpInsnNode(IFEQ,noTrim));
    i.add(new VarInsnNode(ALOAD,0));i.add(new FieldInsnNode(GETFIELD,proto,"g","Ljava/awt/Graphics2D;")); i.add(new VarInsnNode(ALOAD,0));i.add(new FieldInsnNode(GETFIELD,proto,"image","Ljava/awt/image/BufferedImage;"));
    for(int local:new int[]{5,6}) {
      i.add(new VarInsnNode(ALOAD,0));i.add(new VarInsnNode(ALOAD,local));
      i.add(new MethodInsnNode(INVOKEVIRTUAL,proto,"x","(L"+pose+"$Point;)D",false));
    }
    i.add(new VarInsnNode(ALOAD,0));i.add(new FieldInsnNode(GETFIELD,proto,"dx","D"));
    i.add(new MethodInsnNode(INVOKESTATIC,"GamePackage/HeelEdge","begin","(Ljava/awt/Graphics2D;Ljava/awt/image/BufferedImage;DDD)Ljava/lang/Runnable;",false));
    i.add(new VarInsnNode(ASTORE,clip));i.add(noTrim);m.instructions.insert(x,i);break;
  }
  if(disposes!=2)throw new AssertionError();
  for(var x:points)if(x.getOpcode()==RETURN){
    var i=new InsnList();var done=new LabelNode();
    i.add(new VarInsnNode(ALOAD,clip));i.add(new JumpInsnNode(IFNULL,done));
    i.add(new VarInsnNode(ALOAD,clip));i.add(new MethodInsnNode(INVOKEINTERFACE,"java/lang/Runnable","run","()V",true));i.add(done);
    m.instructions.insertBefore(x,i);
  }
  write(p,n);
 }
}
