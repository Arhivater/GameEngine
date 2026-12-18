import java.nio.file.*;
import jdk.internal.org.objectweb.asm.*;
import jdk.internal.org.objectweb.asm.tree.*;
import static jdk.internal.org.objectweb.asm.Opcodes.*;
final class ShieldRimPatch {
 static final String P="GamePackage/FootmanPose", R="GamePackage/FootmanPrototype";
 static void param(InsnList l,String name,String desc){l.add(new VarInsnNode(ALOAD,0));l.add(new FieldInsnNode(GETFIELD,R,name,desc));}
 static void rimMode(InsnList l,int value){l.add(new VarInsnNode(ALOAD,0));l.add(new InsnNode(value));l.add(new FieldInsnNode(PUTFIELD,R,"rimShield","Z"));}
 static void lateShield(InsnList l){
   param(l,"pose","L"+P+";");param(l,"dx","D");param(l,"dy","D");
   l.add(new MethodInsnNode(INVOKESTATIC,"GamePackage/RunCarry","shieldBeforeNear","(L"+P+";DD)Z",false));
 }
 public static void main(String[] args)throws Exception {
   var f=Path.of(args[0]);var n=new ClassNode();new ClassReader(Files.readAllBytes(f)).accept(n,0);
   n.fields.add(new FieldNode(ACC_PRIVATE,"rimShield","Z",null,null));
   var shield=n.methods.stream().filter(m->m.name.equals("shield")).findFirst().orElseThrow();
   var arm=n.methods.stream().filter(m->m.name.equals("arm")).findFirst().orElseThrow();
   var draw=n.methods.stream().filter(m->m.name.equals("draw")).findFirst().orElseThrow();
   MethodInsnNode frontArmShield=null,nearArm=null;
   for(var x:arm.instructions.toArray())if(x instanceof MethodInsnNode v && v.owner.equals(R)&&v.name.equals("shield"))frontArmShield=v;
   for(var x:draw.instructions.toArray())if(x instanceof MethodInsnNode v && v.owner.equals(R)&&v.name.equals("arm"))nearArm=v;
   if(frontArmShield==null||nearArm==null)throw new AssertionError();
   {
     var l=new InsnList();var no=new LabelNode();
     lateShield(l);l.add(new JumpInsnNode(IFEQ,no));
     l.add(new VarInsnNode(ALOAD,0));l.add(new MethodInsnNode(INVOKEVIRTUAL,R,"shield","()V",false));l.add(no);
     draw.instructions.insertBefore(nearArm,l);
   }
   {
     var l=new InsnList();var original=new LabelNode();var skip=new LabelNode();var done=new LabelNode();
     l.add(new VarInsnNode(ILOAD,2));l.add(new JumpInsnNode(IFEQ,original));
     lateShield(l);l.add(new JumpInsnNode(IFNE,skip));l.add(original);arm.instructions.insertBefore(frontArmShield,l);
     var tail=new InsnList();tail.add(new JumpInsnNode(GOTO,done));tail.add(skip);tail.add(new InsnNode(POP));tail.add(done);arm.instructions.insert(frontArmShield,tail);
   }
   int checked=0;
   for(var x:shield.instructions.toArray())if(x instanceof MethodInsnNode v && v.owner.equals("GamePackage/Art")&&v.name.equals("poly")){
    var l=new InsnList();param(l,"rimShield","Z");shield.instructions.insertBefore(x,l);
    var m=new MethodInsnNode(INVOKESTATIC,"GamePackage/ShieldRim","polygon","(Ljava/awt/Graphics2D;I[DZ)V",false);shield.instructions.set(x,m);
    var t=new InsnList();var done=new LabelNode();param(t,"rimShield","Z");t.add(new JumpInsnNode(IFEQ,done));
    t.add(new VarInsnNode(ALOAD,4));t.add(new MethodInsnNode(INVOKEVIRTUAL,"java/awt/Graphics2D","dispose","()V",false));t.add(new InsnNode(RETURN));t.add(done);shield.instructions.insert(m,t);
    checked++;break;
   }
   for(var x:arm.instructions.toArray())if(x.getOpcode()==RETURN){
    var l=new InsnList();var no=new LabelNode();
    l.add(new VarInsnNode(ILOAD,3));l.add(new JumpInsnNode(IFNE,no));
    param(l,"full","Z");l.add(new JumpInsnNode(IFEQ,no));
    param(l,"pose","L"+P+";");l.add(new FieldInsnNode(GETFIELD,P,"runBoot","Z"));l.add(new JumpInsnNode(IFEQ,no));
    param(l,"pose","L"+P+";");param(l,"dx","D");param(l,"dy","D");
    l.add(new MethodInsnNode(INVOKESTATIC,"GamePackage/RunCarry","shieldFront","(L"+P+";DD)Z",false));
    l.add(new JumpInsnNode(IFNE,no));
    rimMode(l,ICONST_1);
    l.add(new VarInsnNode(ALOAD,0));l.add(new MethodInsnNode(INVOKEVIRTUAL,R,"shield","()V",false));
    rimMode(l,ICONST_0);l.add(no);arm.instructions.insertBefore(x,l);checked++;
   }
   if(checked!=2)throw new AssertionError(checked);
   var w=new ClassWriter(ClassWriter.COMPUTE_FRAMES|ClassWriter.COMPUTE_MAXS);n.accept(w);Files.write(f,w.toByteArray());
 }
}
