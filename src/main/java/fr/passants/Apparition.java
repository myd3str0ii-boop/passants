package fr.passants;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Passants.MODID)
public final class Apparition {

    @SubscribeEvent
    public static void demarrage(ServerAboutToStartEvent event) {
        Skins.charger();
    }

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel monde)) return;
        if (monde.dimension() != Level.OVERWORLD || monde.players().isEmpty()) return;

        // Une requête toutes les 1,5 s pour respecter les limites de Mojang.
        if (monde.getGameTime() % 30 == 0) Skins.chercher(monde.getServer(), monde.getRandom());

        if (monde.getGameTime() % Config.INTERVALLE.get() != 0 || !monde.isDay()) return;
        if (!monde.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;

        for (ServerPlayer joueur : monde.players()) {
            if (joueur.isSpectator()) continue;
            int presents = monde.getEntitiesOfClass(PassantEntity.class,
                    joueur.getBoundingBox().inflate(128.0D)).size();
            int places = Config.MAXIMUM.get() - presents;
            if (places > 0) faireApparaitreGroupe(monde, joueur, places);
        }
    }

    private static void faireApparaitreGroupe(ServerLevel monde, ServerPlayer joueur, int places) {
        RandomSource alea = monde.getRandom();
        double angle = alea.nextDouble() * Math.PI * 2;
        double distance = 28 + alea.nextInt(52);
        int cx = (int) Math.floor(joueur.getX() + Math.cos(angle) * distance);
        int cz = (int) Math.floor(joueur.getZ() + Math.sin(angle) * distance);
        int taille = Math.min(places, 1 + alea.nextInt(Config.GROUPE.get()));

        for (int i = 0; i < taille; i++) {
            int x = cx + alea.nextInt(11) - 5;
            int z = cz + alea.nextInt(11) - 5;
            if (!monde.hasChunkAt(new BlockPos(x, 0, z))) continue;
            BlockPos pos = new BlockPos(x, monde.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            BlockPos sol = pos.below();

            if (!monde.isPositionEntityTicking(pos) || !monde.canSeeSky(pos)) continue;
            if (!monde.getBlockState(sol).isFaceSturdy(monde, sol, Direction.UP)) continue;
            if (!monde.getFluidState(pos).isEmpty()) continue;
            if (!monde.noCollision(Passants.PASSANT.get().getAABB(x + 0.5D, pos.getY(), z + 0.5D))) continue;
            if (monde.hasNearbyAlivePlayer(x + 0.5D, pos.getY(), z + 0.5D, 24.0D)) continue;

            PassantEntity passant = Passants.PASSANT.get().create(monde);
            if (passant == null) return;
            passant.moveTo(x + 0.5D, pos.getY(), z + 0.5D, alea.nextFloat() * 360.0F, 0.0F);
            ForgeEventFactory.onFinalizeSpawn(passant, monde, monde.getCurrentDifficultyAt(pos),
                    MobSpawnType.NATURAL, null, null);
            monde.addFreshEntity(passant);
        }
    }

    /** « Empiéter » sur les autres créatures : on refuse une partie de leurs apparitions en surface. */
    @SubscribeEvent
    public static void autresCreatures(MobSpawnEvent.PositionCheck event) {
        if (event.getSpawnType() != MobSpawnType.NATURAL) return;
        MobCategory categorie = event.getEntity().getType().getCategory();
        if (categorie != MobCategory.CREATURE && categorie != MobCategory.MONSTER) return;
        ServerLevel monde = event.getLevel().getLevel();
        if (monde.dimension() != Level.OVERWORLD || !monde.isDay()) return;
        if (monde.canSeeSky(BlockPos.containing(event.getX(), event.getY(), event.getZ()))
                && monde.getRandom().nextDouble() < Config.BLOCAGE.get()) {
            event.setResult(Event.Result.DENY);
        }
    }

    private Apparition() {}
}
