package com.example.basesensor;

import net.fabricmc.api.ModInitializer;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class BaseSensorMod implements ModInitializer {
    public static final String MOD_ID = "basesensor";

    public static final Item BASE_SCANNER = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "base_scanner"),
            new BaseScannerItem(new Item.Settings().maxCount(1)));

    @Override
    public void onInitialize() {
        // Item is registered via the static field above.
    }
}
