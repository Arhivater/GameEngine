import java.nio.file.*;
import jdk.internal.org.objectweb.asm.*;
import jdk.internal.org.objectweb.asm.tree.*;
import static jdk.internal.org.objectweb.asm.Opcodes.*;

/** Isolates the native shield stamp and suppresses the legacy sword in the fall sprite. */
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
        // A fresh renderer's image contains no other parts. Preserve the native
        // shield sprite, projection, face and rim instead of redrawing the prop.
        String owner = "GamePackage/FootmanPrototype";
        String image = "Ljava/awt/image/BufferedImage;";
        var shieldOnly = new MethodNode(ACC_FINAL, "aftermathShield", "()" + image, null, null);
        shieldOnly.instructions.add(new VarInsnNode(ALOAD, 0));
        shieldOnly.instructions.add(new MethodInsnNode(INVOKESPECIAL, owner, "shield", "()V", false));
        shieldOnly.instructions.add(new VarInsnNode(ALOAD, 0));
        shieldOnly.instructions.add(new FieldInsnNode(GETFIELD, owner, "g", "Ljava/awt/Graphics2D;"));
        shieldOnly.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, "java/awt/Graphics2D", "dispose", "()V", false));
        shieldOnly.instructions.add(new VarInsnNode(ALOAD, 0));
        shieldOnly.instructions.add(new FieldInsnNode(GETFIELD, owner, "image", image));
        shieldOnly.instructions.add(new InsnNode(ARETURN));
        node.methods.add(shieldOnly);
        // Route only the renderer's two arm records through the fall pose hook.
        // Outside a body sprite pass the hook returns the original records.
        var draw = node.methods.stream().filter(m -> m.name.equals("draw")
                && m.desc.contains("FootmanPrototype$Kit")).findFirst().orElseThrow();
        int armReads = 0;
        for (var instruction : draw.instructions.toArray()) {
            if (!(instruction instanceof FieldInsnNode field) || field.getOpcode() != GETFIELD
                    || !field.owner.equals("GamePackage/FootmanPose")
                    || !field.desc.equals("LGamePackage/FootmanPose$Arm;")) continue;
            String name = switch (field.name) {
                case "left" -> "bodyLeft";
                case "right" -> "bodyRight";
                default -> throw new IllegalStateException(field.name);
            };
            draw.instructions.set(field, new MethodInsnNode(INVOKESTATIC,"GamePackage/GuardAftermath",name,
                    "(LGamePackage/FootmanPose;)LGamePackage/FootmanPose$Arm;",false));
            armReads++;
        }
        if (armReads != 6) throw new IllegalStateException("Unexpected arm sites: " + armReads);
        var leg = node.methods.stream().filter(m -> m.name.equals("leg")
                && m.desc.equals("(LGamePackage/FootmanPose$Leg;Z)V")).findFirst().orElseThrow();
        int bootReads = 0;
        for (var instruction : leg.instructions.toArray()) {
            if (!(instruction instanceof MethodInsnNode call) || !call.name.equals("boot")
                    || !call.owner.equals("GamePackage/FootmanPose$Leg")
                    || !call.desc.equals("()LGamePackage/FootmanPose$Joint;")) continue;
            leg.instructions.set(call,new MethodInsnNode(INVOKESTATIC,"GamePackage/GuardAftermath","bodyBoot",
                    "(LGamePackage/FootmanPose$Leg;)LGamePackage/FootmanPose$Joint;",false));
            bootReads++;
        }
        if (bootReads != 1) throw new IllegalStateException("Unexpected boot sites: " + bootReads);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_FRAMES|ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        Files.write(path,writer.toByteArray());
    }
}
