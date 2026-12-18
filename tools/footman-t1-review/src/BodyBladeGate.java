import java.nio.file.*;
import jdk.internal.org.objectweb.asm.*;
import jdk.internal.org.objectweb.asm.tree.*;
import static jdk.internal.org.objectweb.asm.Opcodes.*;

/** Suppresses the old sword only while the dedicated fall sprite is being rendered. */
final class BodyBladeGate {
    public static void main(String[] args) throws Exception {
        Path path = Path.of(args[0]);
        ClassNode node = new ClassNode();
        new ClassReader(Files.readAllBytes(path)).accept(node,0);
        var blade = node.methods.stream().filter(m -> m.name.equals("blade") && m.desc.equals("()V")).findFirst().orElseThrow();
        var i = new InsnList(); var original = new LabelNode();
        i.add(new MethodInsnNode(INVOKESTATIC,"GamePackage/GuardAftermath","hideCachedBodyBlade","()Z",false));
        i.add(new JumpInsnNode(IFEQ,original));
        i.add(new InsnNode(RETURN));
        i.add(original);
        blade.instructions.insert(i);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_FRAMES|ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        Files.write(path,writer.toByteArray());
    }
}
