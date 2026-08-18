package com.yuno.soundrepeatfix;

import cpw.mods.fml.common.asm.transformers.deobf.FMLDeobfuscatingRemapper;
import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * ASM coremod that fixes MC-35714 / MC-96204 ("Audio GUI Repeats Sound").
 *
 * <p>Vanilla 1.7.10 calls {@code SoundHandler.resumeSounds()} from
 * {@code Minecraft.displayGuiScreen()} whenever a screen is closed, even when
 * the sound system was never paused. That stray call makes the sound system
 * replay the most recent sound.</p>
 *
 * <p>The patch is deliberately tiny and self-contained:</p>
 * <ul>
 *   <li>capture the previous screen into a fresh local at method entry;</li>
 *   <li>replace the {@code resumeSounds()} invocation with a call to
 *       {@link SoundRepeatFixHooks#maybeResumeSounds(Object, Object, Object)},
 *       which only resumes when actually leaving the pause menu.</li>
 * </ul>
 *
 * <p>It adds no branches and no new frames, so it stays valid on 1.7.10's
 * Java 6 bytecode. All vanilla member references live in
 * {@link SoundRepeatFixHooks}; this transformer only needs two stable SRG
 * names, which it resolves through {@link FMLDeobfuscatingRemapper}.</p>
 */
public class SoundRepeatFixTransformer implements IClassTransformer
{
    private static final String MINECRAFT = "net.minecraft.client.Minecraft";
    private static final String SOUND_HANDLER = "net/minecraft/client/audio/SoundHandler";

    // Stable SRG names (see MCP 1.7.10 "joined.srg").
    private static final String DISPLAY_GUI_SCREEN = "func_147108_a"; // Minecraft.displayGuiScreen(GuiScreen)
    private static final String RESUME_SOUNDS = "func_147687_e";      // SoundHandler.resumeSounds()

    private static final String HOOKS = "com/yuno/soundrepeatfix/SoundRepeatFixHooks";

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass)
    {
        if (basicClass == null || !MINECRAFT.equals(transformedName))
        {
            return basicClass;
        }

        try
        {
            FMLDeobfuscatingRemapper remapper = FMLDeobfuscatingRemapper.INSTANCE;

            ClassNode classNode = new ClassNode();
            new ClassReader(basicClass).accept(classNode, 0);

            MethodNode method = findDisplayGuiScreen(classNode, name, remapper);
            if (method == null)
            {
                log("Could not locate Minecraft.displayGuiScreen; patch skipped.");
                return basicClass;
            }

            MethodInsnNode resumeCall = findResumeCall(method, remapper);
            if (resumeCall == null)
            {
                log("Could not locate SoundHandler.resumeSounds() invocation; patch skipped.");
                return basicClass;
            }

            int oldScreenLocal = method.maxLocals;
            method.maxLocals += 1;

            // Prologue: capture the screen the player is leaving into the new local.
            InsnList prologue = new InsnList();
            prologue.add(new VarInsnNode(Opcodes.ALOAD, 0));
            prologue.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS,
                    "capturePreviousScreen", "(Ljava/lang/Object;)Ljava/lang/Object;"));
            prologue.add(new VarInsnNode(Opcodes.ASTORE, oldScreenLocal));
            method.instructions.insert(prologue);

            // Replace the resumeSounds() call. The SoundHandler receiver is already
            // on the stack (loaded by the original GETFIELD), so we push 'this' and
            // the captured screen and hand all three to the hook.
            InsnList replacement = new InsnList();
            replacement.add(new VarInsnNode(Opcodes.ALOAD, 0));
            replacement.add(new VarInsnNode(Opcodes.ALOAD, oldScreenLocal));
            replacement.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS,
                    "maybeResumeSounds", "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)V"));
            method.instructions.insertBefore(resumeCall, replacement);
            method.instructions.remove(resumeCall);

            ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            classNode.accept(writer);
            log("Patched Minecraft.displayGuiScreen (MC-35714 sound repeat fix).");
            return writer.toByteArray();
        }
        catch (Throwable t)
        {
            log("Failed to patch Minecraft, leaving it unchanged: " + t);
            return basicClass;
        }
    }

    private static MethodNode findDisplayGuiScreen(ClassNode classNode, String notchOwner,
            FMLDeobfuscatingRemapper remapper)
    {
        for (MethodNode m : classNode.methods)
        {
            String srg = remapper.mapMethodName(notchOwner, m.name, m.desc);
            if (DISPLAY_GUI_SCREEN.equals(srg))
            {
                return m;
            }
        }
        return null;
    }

    private static MethodInsnNode findResumeCall(MethodNode method, FMLDeobfuscatingRemapper remapper)
    {
        for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext())
        {
            if (insn instanceof MethodInsnNode && insn.getOpcode() == Opcodes.INVOKEVIRTUAL)
            {
                MethodInsnNode call = (MethodInsnNode) insn;
                String ownerSrg = remapper.map(call.owner);
                String nameSrg = remapper.mapMethodName(call.owner, call.name, call.desc);
                if (SOUND_HANDLER.equals(ownerSrg) && RESUME_SOUNDS.equals(nameSrg) && "()V".equals(call.desc))
                {
                    return call;
                }
            }
        }
        return null;
    }

    private static void log(String message)
    {
        System.out.println("[SoundRepeatFix] " + message);
    }
}
