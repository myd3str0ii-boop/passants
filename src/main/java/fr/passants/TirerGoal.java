package fr.passants;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** Un passant armé tire sur la personne qui le visait. */
class TirerGoal extends Goal {
    private final PassantEntity passant;
    private int delai;

    TirerGoal(PassantEntity passant) {
        this.passant = passant;
        setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return passant.estArme() && passant.cibleDeTir() != null;
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public void start() {
        delai = 20; // le temps de lever l'arme
        Tacz.viser(passant, true);
    }

    @Override
    public void stop() {
        Tacz.viser(passant, false);
        passant.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity cible = passant.cibleDeTir();
        if (cible == null) return;
        passant.getLookControl().setLookAt(cible, 30.0F, 30.0F);

        boolean voit = passant.getSensing().hasLineOfSight(cible);
        if (voit && passant.distanceToSqr(cible) < 20.0D * 20.0D) {
            passant.getNavigation().stop();
        } else {
            passant.getNavigation().moveTo(cible, 1.0D);
        }

        if (--delai > 0 || !voit) return;

        Vec3 depart = passant.getEyePosition();
        Vec3 arrivee = cible.getEyePosition().subtract(0.0D, 0.3D, 0.0D);
        double dx = arrivee.x - depart.x, dy = arrivee.y - depart.y, dz = arrivee.z - depart.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        double erreur = Config.TACZ_IMPRECISION.get();
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0D + passant.getRandom().nextGaussian() * erreur);
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, horizontal)) + passant.getRandom().nextGaussian() * erreur);

        String resultat = Tacz.tirer(passant, pitch, yaw);
        switch (resultat) {
            case "SUCCESS" -> delai = 12 + passant.getRandom().nextInt(10);
            case "NOT_DRAW" -> {
                Tacz.sortir(passant);
                delai = 10;
            }
            case "NO_AMMO", "NOT_GUN", "ID_NOT_EXIST", "INDISPONIBLE" -> passant.rangerArme(true);
            default -> delai = 4; // recharge de l'arme, délai entre deux tirs...
        }
    }
}
