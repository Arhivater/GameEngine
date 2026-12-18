import java.nio.file.*;
import jdk.internal.org.objectweb.asm.*;
import jdk.internal.org.objectweb.asm.tree.*;
import static jdk.internal.org.objectweb.asm.Opcodes.*;
final class AttachCarry {
 static String p="GamePackage/FootmanPose", r="GamePackage/FootmanPrototype", h="GamePackage/RunCarry";
 static String type(String suffix){return "L"+p+"$"+suffix+";";}
 static ClassNode read(Path f)throws Exception{var n=new ClassNode();new ClassReader(Files.readAllBytes(f)).accept(n,0);return n;}
 static void write(Path f,ClassNode n)throws Exception{var w=new ClassWriter(ClassWriter.COMPUTE_FRAMES|ClassWriter.COMPUTE_MAXS);n.accept(w);Files.write(f,w.toByteArray());}
 static InsnList actor(int side) {
  var l=new InsnList();var done=new LabelNode();
  l.add(new VarInsnNode(ILOAD,6));l.add(new JumpInsnNode(IFEQ,done));l.add(new InsnNode(POP));
  l.add(new VarInsnNode(ALOAD,0));l.add(new FieldInsnNode(GETFIELD,p,"chest",type("Joint")));l.add(new InsnNode(side<0?ICONST_M1:ICONST_1));l.add(new VarInsnNode(DLOAD,9));
  l.add(new MethodInsnNode(INVOKESTATIC,h,"arm","("+type("Joint")+"ID)"+type("Arm"),false));l.add(done);return l;
 }
 static InsnList joint(String side,String name) {
  var l=new InsnList();var done=new LabelNode();l.add(new VarInsnNode(ILOAD,6));l.add(new JumpInsnNode(IFEQ,done));l.add(new InsnNode(POP));
  l.add(new VarInsnNode(ALOAD,0));l.add(new FieldInsnNode(GETFIELD,p,side,type("Arm")));l.add(new VarInsnNode(DLOAD,9));
  l.add(new MethodInsnNode(INVOKESTATIC,h,name,"("+type("Arm")+"D)"+type("Joint"),false));l.add(done);return l;
 }
 static void behind(InsnList l){
  l.add(new VarInsnNode(ALOAD,0));l.add(new FieldInsnNode(GETFIELD,r,"pose","L"+p+";"));l.add(new VarInsnNode(ALOAD,0));l.add(new FieldInsnNode(GETFIELD,r,"dy","D"));
  l.add(new MethodInsnNode(INVOKESTATIC,h,"bladeBehind","(L"+p+";D)Z",false));
 }
 public static void main(String[] args)throws Exception{
  var root=Path.of(args[0]);var f=root.resolve(p+".class");var n=read(f);
  var c=n.methods.stream().filter(m->m.name.equals("<init>")&&m.desc.contains("$Clip;IID")).findFirst().orElseThrow();
  int hit=0;for(var x:c.instructions.toArray())if(x instanceof FieldInsnNode v && x.getOpcode()==PUTFIELD&&v.owner.equals(p)){
   switch(v.name){
    case "left" -> {c.instructions.insertBefore(x,actor(1));hit++;}
    case "right" -> {c.instructions.insertBefore(x,actor(-1));hit++;}
    case "sword" -> {c.instructions.insertBefore(x,joint("right","sword"));hit++;}
    case "shield" -> {c.instructions.insertBefore(x,joint("left","shield"));hit++;}
   }
  }if(hit!=4)throw new AssertionError(hit);write(f,n);
  f=root.resolve(r+".class");n=read(f);
  var draw=n.methods.stream().filter(m->m.name.equals("draw")).findFirst().orElseThrow();
  var arm=n.methods.stream().filter(m->m.name.equals("arm")).findFirst().orElseThrow();
  for(var x:draw.instructions.toArray())if(x instanceof MethodInsnNode v&&v.name.equals("torso")){
    // Draw the forward-held blade before torso occlusion on rear views only.
    var l=new InsnList();var no=new LabelNode();l.add(new VarInsnNode(ALOAD,0));l.add(new FieldInsnNode(GETFIELD,r,"full","Z"));l.add(new JumpInsnNode(IFEQ,no));behind(l);l.add(new JumpInsnNode(IFEQ,no));
    l.add(new VarInsnNode(ALOAD,0));l.add(new MethodInsnNode(INVOKEVIRTUAL,r,"blade","()V",false));l.add(no);draw.instructions.insertBefore(x,l);hit++;break;
  }
  for(var x:arm.instructions.toArray())if(x instanceof MethodInsnNode v&&v.name.equals("blade")){
    var l=new InsnList();var replace=new LabelNode();var done=new LabelNode();behind(l);l.add(new JumpInsnNode(IFNE,replace));arm.instructions.insertBefore(x,l);
    var tail=new InsnList();tail.add(new JumpInsnNode(GOTO,done));tail.add(replace);tail.add(new InsnNode(POP));tail.add(done);arm.instructions.insert(x,tail);hit++;break;
  }
  MethodInsnNode lastShield=null;
  for(var x:draw.instructions.toArray())if(x instanceof MethodInsnNode v && v.name.equals("shield"))lastShield=v;
  if(lastShield==null)throw new AssertionError();
  {
    var l=new InsnList();var skip=new LabelNode();var done=new LabelNode();
    l.add(new VarInsnNode(ALOAD,0));l.add(new FieldInsnNode(GETFIELD,r,"pose","L"+p+";"));l.add(new FieldInsnNode(GETFIELD,p,"runBoot","Z"));l.add(new JumpInsnNode(IFNE,skip));draw.instructions.insertBefore(lastShield,l);
    var tail=new InsnList();tail.add(new JumpInsnNode(GOTO,done));tail.add(skip);tail.add(new InsnNode(POP));tail.add(done);draw.instructions.insert(lastShield,tail);
  }
  for(var x:arm.instructions.toArray())if(x.getOpcode()==RETURN){
    var l=new InsnList();var no=new LabelNode();
    l.add(new VarInsnNode(ILOAD,3));l.add(new JumpInsnNode(IFNE,no));
    l.add(new VarInsnNode(ALOAD,0));l.add(new FieldInsnNode(GETFIELD,r,"full","Z"));l.add(new JumpInsnNode(IFEQ,no));
    l.add(new VarInsnNode(ALOAD,0));l.add(new FieldInsnNode(GETFIELD,r,"pose","L"+p+";"));
    for(String axis:new String[]{"dx","dy"}){l.add(new VarInsnNode(ALOAD,0));l.add(new FieldInsnNode(GETFIELD,r,axis,"D"));}
    l.add(new MethodInsnNode(INVOKESTATIC,h,"shieldFront","(L"+p+";DD)Z",false));
    l.add(new JumpInsnNode(IFEQ,no));l.add(new VarInsnNode(ALOAD,0));l.add(new MethodInsnNode(INVOKEVIRTUAL,r,"shield","()V",false));l.add(no);arm.instructions.insertBefore(x,l);
  }
  if(hit!=6)throw new AssertionError(hit);write(f,n);
 }
}
