import java.nio.file.*;
import jdk.internal.org.objectweb.asm.*;
import jdk.internal.org.objectweb.asm.tree.*;
import static jdk.internal.org.objectweb.asm.Opcodes.*;
final class RimOrder {
 static final String P="GamePackage/FootmanPose", R="GamePackage/FootmanPrototype", S="GamePackage/ShieldRim";
 static void param(InsnList l,String name,String desc){l.add(new VarInsnNode(ALOAD,0));l.add(new FieldInsnNode(GETFIELD,R,name,desc));}
 static void cam(InsnList l){param(l,"pose","L"+P+";");param(l,"dx","D");param(l,"dy","D");}
 public static void main(String[] args)throws Exception {
   var f=Path.of(args[0]);var n=new ClassNode();new ClassReader(Files.readAllBytes(f)).accept(n,0);
   var shield=n.methods.stream().filter(m->m.name.equals("shield")).findFirst().orElseThrow();
   var arm=n.methods.stream().filter(m->m.name.equals("arm")).findFirst().orElseThrow();
   MethodInsnNode dispose=null,last=null;
   for(var x:shield.instructions.toArray())if(x instanceof MethodInsnNode v && v.name.equals("dispose"))dispose=v;
   for(var x:arm.instructions.toArray())if(x instanceof MethodInsnNode v && v.owner.equals(R)&&v.name.equals("shield"))last=v;
   if(dispose==null||last==null)throw new AssertionError();
   {
    var l=new InsnList();l.add(new VarInsnNode(ALOAD,4));cam(l);
    l.add(new MethodInsnNode(INVOKESTATIC,S,"paintBeforeArm","(Ljava/awt/Graphics2D;L"+P+";DD)V",false));
    shield.instructions.insertBefore(dispose,l);
   }
   {
    var l=new InsnList();var skip=new LabelNode();var done=new LabelNode();cam(l);
    l.add(new MethodInsnNode(INVOKESTATIC,S,"beforeArm","(L"+P+";DD)Z",false));
    l.add(new JumpInsnNode(IFNE,skip));arm.instructions.insertBefore(last,l);
    var tail=new InsnList();tail.add(new JumpInsnNode(GOTO,done));tail.add(skip);tail.add(new InsnNode(POP));tail.add(done);arm.instructions.insert(last,tail);
   }
   var blade=n.methods.stream().filter(m->m.name.equals("blade")).findFirst().orElseThrow();
   int reads=0;
   for(var x:blade.instructions.toArray())if(x instanceof FieldInsnNode v && v.owner.equals(P)&&v.name.equals("sword")){
       var q=new InsnList();param(q,"dx","D");param(q,"dy","D");blade.instructions.insertBefore(x,q);
       blade.instructions.set(x,new MethodInsnNode(INVOKESTATIC,"GamePackage/RunCarry","readableBlade","(L"+P+";DD)L"+P+"$Joint;",false));reads++;
   }
   if(reads!=2)throw new AssertionError(reads);
   var w=new ClassWriter(ClassWriter.COMPUTE_FRAMES|ClassWriter.COMPUTE_MAXS);n.accept(w);Files.write(f,w.toByteArray());
 }
}
