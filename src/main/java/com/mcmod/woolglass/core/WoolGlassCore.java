package com.mcmod.woolglass.core;

import java.util.Map;
import net.minecraftforge.fml.relauncher.IFMLLoadingPlugin;

/**
 * Coremod entry point. The transformer needs to run before the vanilla Block
 * class is initialised, so that the wool block is created as BlockGlassWool
 * from the very beginning.
 */
@IFMLLoadingPlugin.Name("WoolGlassCore")
@IFMLLoadingPlugin.MCVersion("1.8.9")
@IFMLLoadingPlugin.TransformerExclusions({"com.mcmod.woolglass."})
public class WoolGlassCore implements IFMLLoadingPlugin {
    @Override
    public String[] getASMTransformerClass() {
        return new String[] {"com.mcmod.woolglass.core.WoolBlockTransformer"};
    }

    @Override
    public String getModContainerClass() {
        return null;
    }

    @Override
    public String getSetupClass() {
        return null;
    }

    @Override
    public void injectData(Map<String, Object> data) {
    }

    @Override
    public String getAccessTransformerClass() {
        return null;
    }
}
