package net.rasanovum.roxy.loader;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

public final class RoxyVoxyConfigInitPatch {
    public static final String VOXY_CONFIG = "me/cortex/voxy/client/config/VoxyConfig";
    public static final String VOXY_CLIENT = "me/cortex/voxy/client/VoxyClient";
    private static final String VOXY_COMMON = "me/cortex/voxy/commonImpl/VoxyCommon";
    private static final String CONFIG_DESC = "L" + VOXY_CONFIG + ";";
    private static final String LOADED_FLAG = "roxy$loadedWhenAvailable";
    private static final String RELOAD_METHOD = "roxy$reloadIfUnavailable";

    private RoxyVoxyConfigInitPatch() {
    }

    public static byte[] patchVoxyConfig(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!VOXY_CONFIG.equals(reader.getClassName())) return input;
        ClassNode node = new ClassNode();
        reader.accept(node, ClassReader.EXPAND_FRAMES);
        for (FieldNode field : node.fields) {
            if (LOADED_FLAG.equals(field.name)) return input;
        }
        MethodNode loadOrCreate = node.methods.stream()
                .filter(m -> m.name.equals("loadOrCreate") && m.desc.equals("()" + CONFIG_DESC))
                .findFirst()
                .orElse(null);
        if (loadOrCreate == null) return input;

        JumpInsnNode availabilityBranch = null;
        for (AbstractInsnNode insn = loadOrCreate.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn instanceof MethodInsnNode call
                    && call.getOpcode() == Opcodes.INVOKESTATIC
                    && VOXY_COMMON.equals(call.owner)
                    && "isAvailable".equals(call.name)
                    && "()Z".equals(call.desc)) {
                AbstractInsnNode next = call.getNext();
                if (next instanceof JumpInsnNode jump && jump.getOpcode() == Opcodes.IFEQ) {
                    availabilityBranch = jump;
                    break;
                }
            }
        }
        if (availabilityBranch == null) return input;

        node.fields.add(new FieldNode(
                Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC,
                LOADED_FLAG,
                "Z",
                null,
                null
        ));

        InsnList markLoaded = new InsnList();
        markLoaded.add(new InsnNode(Opcodes.ICONST_1));
        markLoaded.add(new FieldInsnNode(Opcodes.PUTSTATIC, VOXY_CONFIG, LOADED_FLAG, "Z"));
        loadOrCreate.instructions.insert(availabilityBranch, markLoaded);

        MethodNode reload = new MethodNode(
                Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC,
                RELOAD_METHOD,
                "()V",
                null,
                null
        );
        LabelNode done = new LabelNode();
        reload.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC, VOXY_CONFIG, LOADED_FLAG, "Z"));
        reload.instructions.add(new JumpInsnNode(Opcodes.IFNE, done));
        reload.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, VOXY_COMMON, "isAvailable", "()Z", false));
        reload.instructions.add(new JumpInsnNode(Opcodes.IFEQ, done));
        reload.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, VOXY_CONFIG, "loadOrCreate", "()" + CONFIG_DESC, false));
        reload.instructions.add(new FieldInsnNode(Opcodes.PUTSTATIC, VOXY_CONFIG, "CONFIG", CONFIG_DESC));
        reload.instructions.add(done);
        reload.instructions.add(new FrameNode(Opcodes.F_NEW, 0, null, 0, null));
        reload.instructions.add(new InsnNode(Opcodes.RETURN));
        reload.maxStack = 1;
        reload.maxLocals = 0;
        node.methods.add(reload);

        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    public static byte[] patchVoxyClient(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!VOXY_CLIENT.equals(reader.getClassName())) return input;
        ClassNode node = new ClassNode();
        reader.accept(node, ClassReader.EXPAND_FRAMES);
        MethodNode initMethod = node.methods.stream()
                .filter(m -> m.name.equals("initVoxyClient") && m.desc.equals("()V"))
                .findFirst()
                .orElse(null);
        if (initMethod == null) return input;

        for (AbstractInsnNode insn : initMethod.instructions.toArray()) {
            if (insn instanceof MethodInsnNode call
                    && VOXY_CONFIG.equals(call.owner)
                    && RELOAD_METHOD.equals(call.name)) {
                return input;
            }
        }

        boolean patched = false;
        for (AbstractInsnNode insn : initMethod.instructions.toArray()) {
            if (insn instanceof MethodInsnNode call
                    && call.getOpcode() == Opcodes.INVOKESTATIC
                    && VOXY_COMMON.equals(call.owner)
                    && "setInstanceFactory".equals(call.name)) {
                initMethod.instructions.insert(call, new MethodInsnNode(
                        Opcodes.INVOKESTATIC, VOXY_CONFIG, RELOAD_METHOD, "()V", false));
                patched = true;
            }
        }
        if (!patched) return input;

        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }
}
