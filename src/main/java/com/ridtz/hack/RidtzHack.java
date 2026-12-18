package com.ridtz.hack;

import net.fabricmc.api.ClientModInitializer;

public class RidtzHack implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Hacks.init();
    }
}
