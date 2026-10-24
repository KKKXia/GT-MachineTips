package com.kkkxia.gtmachinetips;

import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

import cpw.mods.fml.common.event.FMLPreInitializationEvent;

public class Config {

    public static boolean terminalTall = false;

    private static Configuration configuration;
    private static Property tallProperty;

    public static void load(FMLPreInitializationEvent event) {
        configuration = new Configuration(event.getSuggestedConfigurationFile());
        configuration.load();

        tallProperty = configuration.get("client", "terminalTall", false, "Use the tall terminal layout");
        terminalTall = tallProperty.getBoolean(false);

        if (configuration.hasChanged()) {
            configuration.save();
        }
    }

    public static void setTerminalTall(boolean tall) {
        terminalTall = tall;
        if (tallProperty != null) {
            tallProperty.set(tall);
            configuration.save();
        }
    }
}
