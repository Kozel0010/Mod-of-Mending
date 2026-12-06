package top.outlands.mod_of_mending.transformer.jecharacters;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;

import static org.junit.jupiter.api.Assertions.*;

class JeiSearchTransformerTest {
    private static final String TREE = "mezz/jei/suffixtree/GeneralizedSuffixTree";
    private static final String PINYIN = "me/towdium/jecharacters/util/Match$FakeTree";

    @Test
    void replacesEveryLegacyTreeIncludingRefreshButNotOtherMethods() {
        ClassNode jei = new ClassNode();
        MethodNode first = treeMethod("<init>");
        MethodNode second = treeMethod("<init>");
        MethodNode refresh = treeMethod("refreshIngredients");
        MethodNode unrelated = treeMethod("unrelated");
        jei.methods.add(first);
        jei.methods.add(second);
        jei.methods.add(refresh);
        jei.methods.add(unrelated);

        JeiSearchTransformer.completeLegacyTrees(jei);

        for (MethodNode method : new MethodNode[]{first, second, refresh}) {
            assertEquals(PINYIN, ((TypeInsnNode) method.instructions.getFirst()).desc);
            assertEquals(PINYIN, ((MethodInsnNode) method.instructions.getLast()).owner);
        }
        assertEquals(TREE, ((TypeInsnNode) unrelated.instructions.getFirst()).desc);
        assertEquals(TREE, ((MethodInsnNode) unrelated.instructions.getLast()).owner);
    }

    @Test
    void installsHookOnlyInLegacyTransformer() {
        ClassWriter fixture = new ClassWriter(0);
        fixture.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "Fixture", null, "java/lang/Object", null);
        var legacy = fixture.visitMethod(Opcodes.ACC_PRIVATE, "transformLegacyJei", "(Lorg/objectweb/asm/tree/ClassNode;)V", null, null);
        legacy.visitCode();
        legacy.visitInsn(Opcodes.RETURN);
        legacy.visitMaxs(0, 2);
        legacy.visitEnd();
        var hei = fixture.visitMethod(Opcodes.ACC_PRIVATE, "transformHei", "(Lorg/objectweb/asm/tree/ClassNode;)V", null, null);
        hei.visitCode();
        hei.visitInsn(Opcodes.RETURN);
        hei.visitMaxs(0, 2);
        hei.visitEnd();
        fixture.visitEnd();

        ClassNode result = new ClassNode();
        new ClassReader(new JeiSearchTransformer().transform(fixture.toByteArray())).accept(result, 0);
        MethodNode patched = result.methods.get(0);
        assertEquals(Opcodes.ALOAD, patched.instructions.getFirst().getOpcode());
        assertEquals("completeLegacyTrees", ((MethodInsnNode) patched.instructions.get(1)).name);
        assertEquals(Opcodes.RETURN, result.methods.get(1).instructions.getFirst().getOpcode());
    }

    private static MethodNode treeMethod(String name) {
        MethodNode method = new MethodNode();
        method.name = name;
        method.instructions.add(new TypeInsnNode(Opcodes.NEW, TREE));
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, TREE, "<init>", "()V", false));
        return method;
    }
}
