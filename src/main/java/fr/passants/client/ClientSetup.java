package fr.passants.client;

import fr.passants.Passants;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Passants.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    @SubscribeEvent
    public static void rendus(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Passants.PASSANT.get(), PassantRenderer::new);
    }

    private ClientSetup() {}
}
