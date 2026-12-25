package io.github.kikomola.citycraft;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

// Punto de entrada comun: se carga tanto en cliente como en servidor dedicado.
// No importar aqui nada de net.minecraft.client: haria crashear el servidor.
@Mod(CityCraft.MOD_ID)
public class CityCraft {
    // Debe coincidir con mod_id en gradle.properties
    public static final String MOD_ID = "citycraft";
    public static final Logger LOGGER = LogUtils.getLogger();

    public CityCraft(IEventBus modEventBus, ModContainer container) {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
