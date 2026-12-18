import java.nio.file.*;
import jdk.internal.org.objectweb.asm.*;
import jdk.internal.org.objectweb.asm.tree.*;
import static jdk.internal.org.objectweb.asm.Opcodes.*;
final class WristLayer {
 static final String P="GamePackage/FootmanPose", R="GamePackage/FootmanPrototype", H="GamePackage/RunCarry";
 static void param(InsnList l,String name,String desc){l.add(new VarInsnNode(ALOAD,0));l.add(new FieldInsnNode(GETFIELD,R,name,desc));}
 static void rear(InsnList l) {param(l,"pose","L"+P+";");param(l,"dy","D");l.add(new MethodInsnNode(INVOKESTATIC,H,"rearForearm","(L"+P+";D)Z",false));}
 public static void main(String[] args)throws Exception {
   var f=Path.of(args[0]);var n=new ClassNode();new ClassReader(Files.readAllBytes(f)).accept(n,0);
   var draw=n.methods.stream().filter(m->m.name.equals("draw")).findFirst().orElseThrow();
   var arm=n.methods.stream().filter(m->m.name.equals("arm")).findFirst().orElseThrow();
   int checked=0;
   MethodInsnNode torso=null,near=null;
   for(var x:draw.instructions.toArray())if(x instanceof MethodInsnNode v && v.owner.equals(R)) {
     if(v.name.equals("torso"))torso=v;
     if(v.name.equals("arm"))near=v;
   }
   if(torso==null||near==null)throw new AssertionError();
   // Lay the forward-held arm under the torso silhouette in the three directly rear views.
   {
    var l=new InsnList();var no=new LabelNode();var right=new LabelNode();var go=new LabelNode();
    rear(l);l.add(new JumpInsnNode(IFEQ,no));l.add(new VarInsnNode(ALOAD,0));l.add(new VarInsnNode(ILOAD,2));l.add(new JumpInsnNode(IFEQ,right));
    param(l,"pose","L"+P+";");l.add(new FieldInsnNode(GETFIELD,P,"left","L"+P+"$Arm;"));l.add(new JumpInsnNode(GOTO,go));
    l.add(right);param(l,"pose","L"+P+";");l.add(new FieldInsnNode(GETFIELD,P,"right","L"+P+"$Arm;"));l.add(go);
    l.add(new InsnNode(ICONST_0));l.add(new MethodInsnNode(INVOKEVIRTUAL,R,"arm","(L"+P+"$Arm;Z)V",false));l.add(no);
    draw.instructions.insertBefore(torso,l);
   }
   {
    var l=new InsnList();var skip=new LabelNode();var done=new LabelNode();rear(l);l.add(new JumpInsnNode(IFNE,skip));draw.instructions.insertBefore(near,l);
    var tail=new InsnList();tail.add(new JumpInsnNode(GOTO,done));tail.add(skip);tail.add(new InsnNode(POP));tail.add(new InsnNode(POP2));tail.add(done);draw.instructions.insert(near,tail);
   }
   for(var x:arm.instructions.toArray())if(x instanceof MethodInsnNode v && v.owner.equals("GamePackage/FootmanParts")&&v.name.equals("stamp")){
    var l=new InsnList();param(l,"pose","L"+P+";");l.add(new VarInsnNode(ALOAD,1));param(l,"dx","D");param(l,"dy","D");param(l,"groundPitch","D");arm.instructions.insertBefore(x,l);
    arm.instructions.set(x,new MethodInsnNode(INVOKESTATIC,H,"glove","(Ljava/awt/Graphics2D;Ljava/awt/image/BufferedImage;DDZL"+P+";L"+P+"$Arm;DDD)V",false));checked++;
   }
   if(checked!=1)throw new AssertionError(checked);
   var w=new ClassWriter(ClassWriter.COMPUTE_FRAMES|ClassWriter.COMPUTE_MAXS);n.accept(w);Files.write(f,w.toByteArray());
 }
}
