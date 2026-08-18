package com.yuno.soundrepeatfix;

import cpw.mods.fml.relauncher.IFMLLoadingPlugin;

import java.util.Map;

/**
 * FML coremod entry point.
 *
 * Declared in the jar manifest as FMLCorePlugin, this class is loaded very
 * early (before Minecraft itself) and registers the ASM transformer that
 * patches Minecraft.displayGuiScreen.
 */
@IFMLLoadingPlugin.MCVersion("1.7.10")
public class SoundRepeatFixPlugin implements IFMLLoadingPlugin
{
    @Override
    public String[] getASMTransformerClass()
    {
        return new String[] { "com.yuno.soundrepeatfix.SoundRepeatFixTransformer" };
    }

    @Override
    public String getModContainerClass()
    {
        return null;
    }

    @Override
    public String getSetupClass()
    {
        return null;
    }

    @Override
    public void injectData(Map<String, Object> data)
    {
        // Nothing to read.
    }

    @Override
    public String getAccessTransformerClass()
    {
        return null;
    }
}
