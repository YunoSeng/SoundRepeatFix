package com.yuno.soundrepeatfix;

import cpw.mods.fml.common.Mod;

/**
 * Normal mod container so the mod shows up in the in-game mod list and FML
 * loads mcmod.info. The actual fix is applied by the coremod transformer
 * before this class is ever loaded.
 *
 * <p>No lifecycle handlers are needed: the whole fix lives in the ASM patch,
 * so this class only exists to make the mod visible to FML.</p>
 */
@Mod(modid = SoundRepeatFixMod.MODID,
     name = SoundRepeatFixMod.NAME,
     version = SoundRepeatFixMod.VERSION,
     acceptedMinecraftVersions = "[1.7.10]")
public class SoundRepeatFixMod
{
    public static final String MODID = "soundrepeatfix";
    public static final String NAME = "Sound Repeat Fix";
    // Keep this in sync with `version` in build.gradle (mcmod.info uses ${version}).
    public static final String VERSION = "1.0.0";
}
