package top.outlands.mod_of_mending.transformer.jecharacters;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import top.outlands.foundation.IExplicitTransformer;

/** Completes JECharacters' legacy JEI index replacement when its own transformer runs. */
public final class JeiSearchTransformer implements IExplicitTransformer {
    private static final String TREE = "mezz/jei/suffixtree/GeneralizedSuffixTree";
    private static final String PINYIN_TREE = "me/towdium/jecharacters/util/Match$FakeTree";

    @Override
    public byte[] transform(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if (!method.name.equals("transformLegacyJei") || !method.desc.equals("(Lorg/objectweb/asm/tree/ClassNode;)V")) continue;
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (insn.getOpcode() == Opcodes.RETURN) {
                    InsnList hook = new InsnList();
                    hook.add(new VarInsnNode(Opcodes.ALOAD, 1));
                    hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                            "top/outlands/mod_of_mending/transformer/jecharacters/JeiSearchTransformer",
                            "completeLegacyTrees", "(Lorg/objectweb/asm/tree/ClassNode;)V", false));
                    method.instructions.insertBefore(insn, hook);
                }
            }
            ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            node.accept(writer);
            return writer.toByteArray();
        }
        return bytes;
    }

    public static void completeLegacyTrees(ClassNode jei) {
        for (MethodNode method : jei.methods) {
            if (!method.name.equals("<init>") && !method.name.equals("refreshIngredients")) continue;
            for (AbstractInsnNode insn : method.instructions) {
                if (insn instanceof TypeInsnNode type && insn.getOpcode() == Opcodes.NEW && type.desc.equals(TREE)) {
                    type.desc = PINYIN_TREE;
                } else if (insn instanceof MethodInsnNode call && insn.getOpcode() == Opcodes.INVOKESPECIAL
                        && call.owner.equals(TREE) && call.name.equals("<init>") && call.desc.equals("()V")) {
                    call.owner = PINYIN_TREE;
                }
            }
        }
    }
}
