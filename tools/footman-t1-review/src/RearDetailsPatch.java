import java.nio.file.*;
import jdk.internal.org.objectweb.asm.*;
import jdk.internal.org.objectweb.asm.tree.*;
import static jdk.internal.org.objectweb.asm.Opcodes.*;
final class RearDetailsPatch {
 static final String P="GamePackage/FootmanPose", R="GamePackage/FootmanPrototype", H="GamePackage/RearDetails";
 static void param(InsnList l,String name,String desc){l.add(new VarInsnNode(ALOAD,0));l.add(new FieldInsnNode(GETFIELD,R,name,desc));}
 static void rear(InsnList l){param(l,"pose","L"+P+";");param(l,"dy","D");l.add(new MethodInsnNode(INVOKESTATIC,H,"shinInFront","(L"+P+";D)Z",false));}
 public static void main(String[] args)throws Exception {
   var f=Path.of(args[0]);var n=new ClassNode();new ClassReader(Files.readAllBytes(f)).accept(n,0);
   var leg=n.methods.stream().filter(m->m.name.equals("leg")).findFirst().orElseThrow();
   var head=n.methods.stream().filter(m->m.name.equals("head")).findFirst().orElseThrow();
   int checked=0;
   for(var x:head.instructions.toArray())if(x instanceof MethodInsnNode v && v.owner.equals("GamePackage/FootmanParts")&&v.name.equals("stamp")){
    var l=new InsnList();param(l,"dx","D");param(l,"dy","D");head.instructions.insertBefore(x,l);
    head.instructions.set(x,new MethodInsnNode(INVOKESTATIC,H,"stamp","(Ljava/awt/Graphics2D;Ljava/awt/image/BufferedImage;DDZDD)V",false));checked++;break;
   }
   LabelNode shin=new LabelNode(),boot=new LabelNode(),done=new LabelNode();
   int disposes=0;
   for(var x:leg.instructions.toArray())if(x instanceof MethodInsnNode v&&v.owner.equals("java/awt/Graphics2D")&&v.name.equals("dispose")){
     disposes++;
     if(disposes==1){var l=new InsnList();rear(l);l.add(new JumpInsnNode(IFNE,boot));l.add(shin);leg.instructions.insert(x,l);}
     if(disposes==2){var l=new InsnList();rear(l);l.add(new JumpInsnNode(IFNE,done));l.add(boot);leg.instructions.insert(x,l);}
   }
   for(var x:leg.instructions.toArray())if(x.getOpcode()==RETURN){
    var l=new InsnList();rear(l);l.add(new JumpInsnNode(IFNE,shin));l.add(done);leg.instructions.insertBefore(x,l);checked++;
   }
   if(checked!=2||disposes!=3)throw new AssertionError(checked+"/"+disposes);
   var w=new ClassWriter(ClassWriter.COMPUTE_FRAMES|ClassWriter.COMPUTE_MAXS);n.accept(w);Files.write(f,w.toByteArray());
 }
}
