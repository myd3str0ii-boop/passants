package fr.passants;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Repère les passants que les joueurs visent avec une arme TACZ. */
@Mod.EventBusSubscriber(modid = Passants.MODID)
public final class Menaces {

    @SubscribeEvent
    public static void tickJoueur(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side.isClient()) return;
        if (!(event.player instanceof ServerPlayer joueur) || joueur.tickCount % 4 != 0) return;
        if (joueur.isSpectator() || !Tacz.enJoue(joueur)) return;

        double portee = Config.TACZ_PORTEE.get();
        Vec3 debut = joueur.getEyePosition();
        Vec3 direction = joueur.getLookAngle().scale(portee);
        Vec3 fin = debut.add(direction);
        AABB zone = joueur.getBoundingBox().expandTowards(direction).inflate(2.0D);

        for (PassantEntity passant : joueur.level().getEntitiesOfClass(PassantEntity.class, zone)) {
            if (passant.getBoundingBox().inflate(0.4D).clip(debut, fin).isPresent()
                    && joueur.hasLineOfSight(passant)) {
                passant.estVise(joueur);
            }
        }
    }

    private Menaces() {}
}
