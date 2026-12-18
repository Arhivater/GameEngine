import java.nio.file.*;
import jdk.internal.org.objectweb.asm.*;
import jdk.internal.org.objectweb.asm.tree.*;
import static jdk.internal.org.objectweb.asm.Opcodes.*;

/** Installs the visual hook in the exact Guard playtest JAR, without modifying save/timer code. */
final class GuardAftermathPatch {
    public static void main(String[] args) throws Exception {
        Path path = Path.of(args[0]);
        ClassNode node = new ClassNode();
        new ClassReader(Files.readAllBytes(path)).accept(node,0);
        int fall = 0, draw = 0;
        for (var m : node.methods) {
            var instructions = m.instructions.toArray();
            if (m.name.equals("fall")) {
                for (var x : instructions)
                    if (x instanceof MethodInsnNode v && v.name.equals("add") && v.owner.equals("GamePackage/Aftermath")) {
                        var i = new InsnList();
                        i.add(new VarInsnNode(ALOAD,1)); i.add(new VarInsnNode(ALOAD,2));
                        i.add(new MethodInsnNode(INVOKESTATIC,"GamePackage/GuardAftermath","mark",
                                "(LGamePackage/Aftermath$Trace;LGamePackage/Mission;LGamePackage/GameEntity;)LGamePackage/Aftermath$Trace;",false));
                        m.instructions.insertBefore(x,i);
                        fall++;
                    }
            } else if (m.name.equals("draw")) {
                MethodInsnNode dispose = null;
                for (var x : instructions)
                    if (x instanceof MethodInsnNode v && v.name.equals("dispose") && v.owner.equals("java/awt/Graphics2D"))
                        dispose = v;
                if (dispose == null) throw new AssertionError("Missing graphics cleanup");
                var close = new LabelNode();
                m.instructions.insertBefore(dispose.getPrevious(),close);
                for (var x : instructions)
                    if (x instanceof MethodInsnNode v && v.name.equals("scale") && v.owner.equals("java/awt/Graphics2D")) {
                        var i = new InsnList();
                        i.add(new VarInsnNode(ALOAD,10)); i.add(new VarInsnNode(ALOAD,6));
                        i.add(new VarInsnNode(ILOAD,7)); i.add(new VarInsnNode(ILOAD,3));
                        i.add(new VarInsnNode(ALOAD,4)); i.add(new VarInsnNode(ALOAD,2));
                        i.add(new MethodInsnNode(INVOKESTATIC,"GamePackage/GuardAftermath","draw",
                                "(Ljava/awt/Graphics2D;LGamePackage/Aftermath$Trace;IILGamePackage/Camera;LGamePackage/Mission;)Z",false));
                        i.add(new JumpInsnNode(IFNE,close));
                        m.instructions.insert(x,i); draw++; break;
                    }
            }
        }
        if (fall != 1 || draw != 1) throw new AssertionError("Unexpected hooks "+fall+"/"+draw);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_FRAMES|ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        Files.write(path,writer.toByteArray());
    }
}
