package com.ridtz.hack;

import net.minecraft.client.Minecraft;

public abstract class Hack {
    protected static final Minecraft mc = Minecraft.getInstance();

    public final String name;
    public final String desc;
    public boolean enabled;

    protected Hack(String name, String desc) {
        this.name = name;
        this.desc = desc;
    }

    public void toggle() {
        enabled = !enabled;
        if (enabled) onEnable(); else onDisable();
    }

    public void onEnable() {}
    public void onDisable() {}
    /** Antes del tick del jugador. */
    public void onStart() {}
    /** Despues del tick del jugador. */
    public void onEnd() {}
}
