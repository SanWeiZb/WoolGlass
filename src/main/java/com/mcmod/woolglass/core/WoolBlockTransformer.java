package com.mcmod.woolglass.core;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * Replaces the wool block's constructor call in Block's static initializer:
 *
 *   new BlockColored(Material.cloth)
 *       -> new BlockGlassWool(Material.cloth)
 *
 * The search intentionally anchors on the exact string literal "wool" (the
 * block registry name) instead of Minecraft class names, because coremods on
 * 1.8.9 run before FML's deobfuscation transformer in a normal game launch.
 * That keeps the transformer correct in both the deobfuscated development
 * environment and a normal obfuscated client.
 */
public class WoolBlockTransformer implements IClassTransformer {
    private static final String BLOCK_CLASS = "net.minecraft.block.Block";
    private static final String GLASS_WOOL_BLOCK = "com/mcmod/woolglass/block/BlockGlassWool";
    private static final String WOOL_REGISTRY_NAME = "wool";

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (basicClass == null) {
            return null;
        }
        if (!BLOCK_CLASS.equals(name) && !BLOCK_CLASS.equals(transformedName)) {
            return basicClass;
        }

        try {
            ClassReader reader = new ClassReader(basicClass);
            ClassNode classNode = new ClassNode();
            reader.accept(classNode, 0);

            boolean patched = false;
            // The block registrations live in Block.registerBlocks() in 1.8.9,
            // not in <clinit>. Search every method so we do not depend on the
            // method name (which is remapped/obfuscated in a normal launch).
            for (MethodNode method : classNode.methods) {
                if (patchMethod(method)) {
                    patched = true;
                    System.out.println("[WoolGlass] Patched method " + method.name + method.desc + " in Block.");
                    break;
                }
            }

            if (!patched) {
                System.out.println("[WoolGlass] Could not find the wool registration in Block (name="
                        + name + ", transformedName=" + transformedName + "). Transparency disabled.");
                return basicClass;
            }

            ClassWriter writer = new ClassWriter(reader, 0);
            classNode.accept(writer);
            System.out.println("[WoolGlass] Redirected the wool block to BlockGlassWool (name="
                    + name + ", transformedName=" + transformedName + ").");
            return writer.toByteArray();
        } catch (Throwable throwable) {
            // Never prevent the game from starting because of this cosmetic
            // mod; fall back to vanilla wool instead.
            System.out.println("[WoolGlass] Failed to transform net.minecraft.block.Block; transparency disabled.");
            throwable.printStackTrace();
            return basicClass;
        }
    }

    private static boolean patchMethod(MethodNode clinit) {
        for (int i = 0; i < clinit.instructions.size(); i++) {
            AbstractInsnNode instruction = clinit.instructions.get(i);
            if (!(instruction instanceof LdcInsnNode)) {
                continue;
            }

            Object constant = ((LdcInsnNode) instruction).cst;
            if (!WOOL_REGISTRY_NAME.equals(constant)) {
                continue;
            }

            int nextIndex = nextRealInstruction(clinit, i + 1);
            if (nextIndex >= clinit.instructions.size()) {
                return false;
            }

            AbstractInsnNode next = clinit.instructions.get(nextIndex);
            if (!(next instanceof TypeInsnNode) || next.getOpcode() != Opcodes.NEW) {
                continue;
            }

            MethodInsnNode constructorCall = findConstructorCall(clinit, nextIndex + 1);
            if (constructorCall == null) {
                return false;
            }

            ((TypeInsnNode) next).desc = GLASS_WOOL_BLOCK;
            constructorCall.owner = GLASS_WOOL_BLOCK;
            return true;
        }
        return false;
    }

    private static int nextRealInstruction(MethodNode method, int index) {
        int current = index;
        while (current < method.instructions.size() && method.instructions.get(current).getOpcode() < 0) {
            current++;
        }
        return current;
    }

    private static MethodInsnNode findConstructorCall(MethodNode method, int index) {
        int limit = Math.min(method.instructions.size(), index + 12);
        for (int i = index; i < limit; i++) {
            AbstractInsnNode instruction = method.instructions.get(i);
            if (instruction.getOpcode() < 0) {
                continue;
            }
            if (instruction.getOpcode() == Opcodes.NEW) {
                // Another object allocation before the constructor call means
                // this is not the simple "new BlockColored(...)" pattern.
                return null;
            }
            if (instruction instanceof MethodInsnNode) {
                MethodInsnNode call = (MethodInsnNode) instruction;
                if (call.getOpcode() == Opcodes.INVOKESPECIAL && "<init>".equals(call.name)) {
                    return call;
                }
            }
        }
        return null;
    }
}
