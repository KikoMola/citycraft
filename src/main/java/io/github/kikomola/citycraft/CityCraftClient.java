package io.github.kikomola.citycraft;

import io.github.kikomola.citycraft.client.ClientEvents;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

// Punto de entrada de cliente: no se carga en servidores dedicados,
// asi que aqui si se puede usar codigo de net.minecraft.client.
@Mod(value = CityCraft.MOD_ID, dist = Dist.CLIENT)
public class CityCraftClient {
    public CityCraftClient(IEventBus modEventBus, ModContainer container) {
        ClientEvents.register(modEventBus);
        container.registerConfig(ModConfig.Type.CLIENT, ClientEvents.OPTIONS);
    }
}
