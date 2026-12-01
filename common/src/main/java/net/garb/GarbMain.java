package net.garb;

import net.garb.init.ConfigInit;
import net.minecraft.resources.Identifier;

public class GarbMain {

    public static final String MOD_ID = "garb";

    public static void init() {
        ConfigInit.init();
    }

    public static Identifier identifierOf(String name) {
        return Identifier.fromNamespaceAndPath(MOD_ID, name);
    }
}
