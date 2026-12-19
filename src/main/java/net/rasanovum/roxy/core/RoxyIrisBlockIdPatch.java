package net.rasanovum.roxy.core;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

import static org.objectweb.asm.Opcodes.ACC_FINAL;
import static org.objectweb.asm.Opcodes.ACC_PRIVATE;
import static org.objectweb.asm.Opcodes.ACC_STATIC;
import static org.objectweb.asm.Opcodes.ACC_SYNTHETIC;
import static org.objectweb.asm.Opcodes.ACC_VOLATILE;
import static org.objectweb.asm.Opcodes.ALOAD;
import static org.objectweb.asm.Opcodes.CHECKCAST;
import static org.objectweb.asm.Opcodes.DUP;
import static org.objectweb.asm.Opcodes.ICONST_0;
import static org.objectweb.asm.Opcodes.ILOAD;
import static org.objectweb.asm.Opcodes.INVOKESTATIC;
import static org.objectweb.asm.Opcodes.INVOKEVIRTUAL;
import static org.objectweb.asm.Opcodes.NEW;

public final class RoxyIrisBlockIdPatch {
    public static final String MODEL_FACTORY = "me/cortex/voxy/client/core/model/ModelFactory";
    public static final String IRIS_RENDER_PIPELINE = "me/cortex/voxy/client/core/IrisVoxyRenderPipeline";

    private static final String BRIDGE = "net/rasanovum/roxy/bridge/RoxyIrisBlockIdBridge";
    private static final String MODEL_ENTRY = MODEL_FACTORY + "$ModelEntry";
    private static final String OBJECT_2_INT_MAP = "it/unimi/dsi/fastutil/objects/Object2IntMap";
    private static final String FACTORY_MARKER = "roxy$irisBlockIdPatched";
    private static final String PIPELINE_MARKER = "roxy$irisPipelineBlockIdPatched";

    private RoxyIrisBlockIdPatch() {
    }

    public static byte[] patch(byte[] input) {
        ClassReader reader = new ClassReader(input);
        String className = reader.getClassName();
        if (className.equals(MODEL_FACTORY)) return patchModelFactory(reader, input);
        if (className.equals(IRIS_RENDER_PIPELINE)) return patchIrisPipeline(reader, input);
        return input;
    }

    private static byte[] patchModelFactory(ClassReader reader, byte[] input) {
        ClassNode node = new ClassNode();
        reader.accept(node, ClassReader.EXPAND_FRAMES);
        if (hasField(node, FACTORY_MARKER)) return input;

        int volatileFields = 0;
        for (FieldNode field : node.fields) {
            if (field.name.equals("customBlockStateIdMapping")) {
                field.access |= ACC_VOLATILE;
                volatileFields++;
            }
        }
        if (volatileFields != 1) {
            throw new IllegalStateException("Roxy: unsupported Voxy ModelFactory customBlockStateIdMapping count " + volatileFields);
        }

        int initHooks = 0;
        int entryHooks = 0;
        for (MethodNode method : node.methods) {
            if (method.name.equals("<init>")) {
                for (AbstractInsnNode insn : method.instructions.toArray()) {
                    if (!(insn instanceof MethodInsnNode call)
                            || call.getOpcode() != INVOKEVIRTUAL
                            || !call.owner.equals(MODEL_FACTORY)
                            || !call.name.equals("addEntry")
                            || !call.desc.equals("(I)Z")) {
                        continue;
                    }
                    AbstractInsnNode zero = previousRealInstruction(call);
                    AbstractInsnNode self = previousRealInstruction(zero);
                    if (zero == null || zero.getOpcode() != ICONST_0
                            || !(self instanceof VarInsnNode load) || load.getOpcode() != ALOAD || load.var != 0) {
                        throw new IllegalStateException("Roxy: unsupported Voxy ModelFactory.<init> addEntry(0) layout");
                    }
                    InsnList hook = new InsnList();
                    hook.add(new VarInsnNode(ALOAD, 0));
                    hook.add(new MethodInsnNode(
                            INVOKESTATIC,
                            BRIDGE,
                            "preInitializeModelFactory",
                            "(Ljava/lang/Object;)V",
                            false
                    ));
                    method.instructions.insertBefore(self, hook);
                    initHooks++;
                }
            }
            if (method.name.equals("processTextureBakeResult")) {
                for (AbstractInsnNode insn : method.instructions.toArray()) {
                    if (!(insn instanceof TypeInsnNode type)
                            || type.getOpcode() != NEW
                            || !type.desc.equals(MODEL_ENTRY)) {
                        continue;
                    }
                    AbstractInsnNode dup = nextRealInstruction(type);
                    AbstractInsnNode textures = nextRealInstruction(dup);
                    AbstractInsnNode fluidId = nextRealInstruction(textures);
                    if (dup == null || dup.getOpcode() != DUP
                            || !(textures instanceof VarInsnNode texLoad) || texLoad.getOpcode() != ALOAD || texLoad.var != 3
                            || !(fluidId instanceof VarInsnNode fluidLoad) || fluidLoad.getOpcode() != ILOAD || fluidLoad.var != 9) {
                        throw new IllegalStateException("Roxy: unsupported Voxy ModelEntry construction layout");
                    }
                    InsnList hook = new InsnList();
                    hook.add(new VarInsnNode(ALOAD, 0));
                    hook.add(new VarInsnNode(ALOAD, 2));
                    hook.add(new VarInsnNode(ILOAD, 9));
                    hook.add(new MethodInsnNode(
                            INVOKESTATIC,
                            BRIDGE,
                            "packFluidAndCustomId",
                            "(Ljava/lang/Object;Ljava/lang/Object;I)I",
                            false
                    ));
                    method.instructions.insertBefore(fluidId, hook);
                    method.instructions.remove(fluidId);
                    entryHooks++;
                }
            }
        }
        if (initHooks != 1 || entryHooks != 1) {
            throw new IllegalStateException("Roxy: unsupported Voxy ModelFactory Iris block ID layout: "
                    + initHooks + "/" + entryHooks);
        }

        node.fields.add(new FieldNode(
                ACC_PRIVATE | ACC_STATIC | ACC_FINAL | ACC_SYNTHETIC,
                FACTORY_MARKER,
                "Z",
                null,
                Boolean.TRUE
        ));
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static byte[] patchIrisPipeline(ClassReader reader, byte[] input) {
        ClassNode node = new ClassNode();
        reader.accept(node, ClassReader.EXPAND_FRAMES);
        if (hasField(node, PIPELINE_MARKER)) return input;

        int hooks = 0;
        String setterDesc = "(L" + OBJECT_2_INT_MAP + ";)V";
        for (MethodNode method : node.methods) {
            if (!method.name.equals("setupExtraModelBakeryData")) continue;
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (!(insn instanceof MethodInsnNode call)
                        || call.getOpcode() != INVOKEVIRTUAL
                        || !call.owner.equals(MODEL_FACTORY)
                        || !call.name.equals("setCustomBlockStateMapping")
                        || !call.desc.equals(setterDesc)) {
                    continue;
                }
                InsnList hook = new InsnList();
                hook.add(new MethodInsnNode(
                        INVOKESTATIC,
                        BRIDGE,
                        "resolveBlockStateIds",
                        "(Ljava/lang/Object;)Ljava/lang/Object;",
                        false
                ));
                hook.add(new TypeInsnNode(CHECKCAST, OBJECT_2_INT_MAP));
                method.instructions.insertBefore(call, hook);
                hooks++;
            }
        }
        if (hooks != 1) {
            throw new IllegalStateException("Roxy: unsupported Voxy IrisVoxyRenderPipeline setupExtraModelBakeryData count " + hooks);
        }

        node.fields.add(new FieldNode(
                ACC_PRIVATE | ACC_STATIC | ACC_FINAL | ACC_SYNTHETIC,
                PIPELINE_MARKER,
                "Z",
                null,
                Boolean.TRUE
        ));
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static boolean hasField(ClassNode node, String name) {
        for (FieldNode field : node.fields) {
            if (field.name.equals(name)) return true;
        }
        return false;
    }

    private static AbstractInsnNode previousRealInstruction(AbstractInsnNode instruction) {
        if (instruction == null) return null;
        AbstractInsnNode previous = instruction.getPrevious();
        while (previous != null && previous.getOpcode() < 0) previous = previous.getPrevious();
        return previous;
    }

    private static AbstractInsnNode nextRealInstruction(AbstractInsnNode instruction) {
        if (instruction == null) return null;
        AbstractInsnNode next = instruction.getNext();
        while (next != null && next.getOpcode() < 0) next = next.getNext();
        return next;
    }
}
