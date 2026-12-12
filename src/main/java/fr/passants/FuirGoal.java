package fr.passants;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** Fuite : pour les peureux, et pour les bagarreurs presque morts. */
class FuirGoal extends Goal {
    private final PassantEntity passant;
    private Vec3 destination;

    FuirGoal(PassantEntity passant) {
        this.passant = passant;
        setFlags(EnumSet.of(Goal.Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        LivingEntity agresseur = passant.sourceDeFrayeur();
        if (agresseur == null) return false;
        destination = DefaultRandomPos.getPosAway(passant, 16, 7, agresseur.position());
        return destination != null;
    }

    @Override
    public void start() {
        passant.getNavigation().moveTo(destination.x, destination.y, destination.z, 1.4D);
    }

    @Override
    public boolean canContinueToUse() {
        return !passant.getNavigation().isDone() && passant.sourceDeFrayeur() != null;
    }
}
