package com.mcmod.woolglass;

import com.mcmod.woolglass.block.BlockGlassWool;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * The visible mod entry point. The real work is done by the coremod
 * (WoolGlassCore), which replaces the wool block implementation before the
 * game finishes registering blocks. This class only reports whether the
 * replacement succeeded.
 */
@Mod(modid = WoolGlassMod.MODID, name = "Wool Glass", version = WoolGlassMod.VERSION, clientSideOnly = true)
public class WoolGlassMod {
    public static final String MODID = "woolglass";
    public static final String VERSION = "1.0.0";

    private static final Logger LOGGER = LogManager.getLogger(MODID);

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        Block wool = Blocks.wool;
        if (wool instanceof BlockGlassWool) {
            LOGGER.info("Wool block is now rendered as translucent stained glass ({}).", wool.getClass().getName());
        } else {
            LOGGER.error("Wool block is still {}; the transparent-wool coremod did not apply.", wool.getClass().getName());
        }
    }
}
