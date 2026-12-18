import java.nio.file.*;
import jdk.internal.org.objectweb.asm.*;
import jdk.internal.org.objectweb.asm.tree.*;
import static jdk.internal.org.objectweb.asm.Opcodes.*;
final class BladeLength {
 static final String P="GamePackage/FootmanPose", R="GamePackage/FootmanPrototype";
 static void param(InsnList l,String name,String desc){l.add(new VarInsnNode(ALOAD,0));l.add(new FieldInsnNode(GETFIELD,R,name,desc));}
 public static void main(String[] args)throws Exception {
   var f=Path.of(args[0]);var n=new ClassNode();new ClassReader(Files.readAllBytes(f)).accept(n,0);
   var m=n.methods.stream().filter(v->v.name.equals("blade")).findFirst().orElseThrow();
   int stores=0;
   for(var x:m.instructions.toArray())if(x instanceof VarInsnNode v && v.getOpcode()==DSTORE && v.var==3){
     var l=new InsnList();param(l,"pose","L"+P+";");param(l,"dy","D");
     l.add(new MethodInsnNode(INVOKESTATIC,"GamePackage/RunCarry","bladePixels","(DL"+P+";D)D",false));m.instructions.insertBefore(x,l);stores++;
   }
   if(stores!=1)throw new AssertionError(stores);
   var w=new ClassWriter(ClassWriter.COMPUTE_FRAMES|ClassWriter.COMPUTE_MAXS);n.accept(w);Files.write(f,w.toByteArray());
 }
}
