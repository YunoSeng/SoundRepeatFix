package com.yuno.soundrepeatfix;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.server.integrated.IntegratedServer;

/**
 * Runtime hooks invoked by the bytecode patch injected into
 * net.minecraft.client.Minecraft.displayGuiScreen.
 *
 * <p>Every vanilla reference is kept in this class. It is written against the
 * deobfuscated (MCP) names and, like any other mod class, is re-obfuscated to
 * the SRG names by the normal Forge build step. That keeps the ASM transformer
 * completely independent of the game's obfuscated method/field names.</p>
 */
public final class SoundRepeatFixHooks
{
    private SoundRepeatFixHooks() {}

    /**
     * Captures the screen that is about to be replaced.
     *
     * Invoked at the very start of displayGuiScreen. At that point the
     * {@code currentScreen} field still holds the screen the player is
     * leaving; by the time the buggy {@code resumeSounds()} call runs the
     * field has already been reassigned, so this is the only reliable way to
     * know where the player came from.
     */
    public static Object capturePreviousScreen(Object mc)
    {
        return ((Minecraft) mc).currentScreen;
    }

    /**
     * The official MC-35714 / MC-96204 fix.
     *
     * {@code SoundHandler.resumeSounds()} must only run when the player is
     * closing the in-game pause menu (GuiIngameMenu) in single-player that is
     * NOT open to LAN. On every other GUI transition the call is what causes
     * the sound system to replay the last sound, so we suppress it.
     *
     * @param soundHandler the SoundHandler receiver already loaded by the
     *                     original {@code this.mcSoundHandler.resumeSounds()}
     *                     expression.
     * @param mcObj        {@code this} (the Minecraft instance).
     * @param oldScreen    the screen captured at method entry.
     */
    public static void maybeResumeSounds(Object soundHandler, Object mcObj, Object oldScreen)
    {
        if (!(oldScreen instanceof GuiIngameMenu))
        {
            return;
        }

        Minecraft mc = (Minecraft) mcObj;
        if (!mc.isSingleplayer())
        {
            return;
        }

        IntegratedServer server = mc.getIntegratedServer();
        if (server == null || server.getPublic())
        {
            return;
        }

        ((SoundHandler) soundHandler).resumeSounds();
    }
}
