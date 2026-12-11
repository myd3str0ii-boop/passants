package fr.passants;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import java.util.EnumSet;

/** De temps en temps, un passant cherche une porte proche et va de l'autre côté. */
class PasserPorteGoal extends Goal {
    private final PassantEntity passant;
    private BlockPos cible;

    PasserPorteGoal(PassantEntity passant) {
        this.passant = passant;
        setFlags(EnumSet.of(Goal.Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (passant.getRandom().nextInt(reducedTickDelay(300)) != 0) return false;
        BlockPos ici = passant.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(ici.offset(-10, -1, -10), ici.offset(10, 1, 10))) {
            BlockState etat = passant.level().getBlockState(pos);
            if (DoorBlock.isWoodenDoor(etat) && etat.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER) {
                Direction face = etat.getValue(DoorBlock.FACING);
                int cote = (ici.getX() - pos.getX()) * face.getStepX() + (ici.getZ() - pos.getZ()) * face.getStepZ();
                cible = pos.immutable().relative(cote > 0 ? face.getOpposite() : face, 2);
                return true;
            }
        }
        return false;
    }

    @Override
    public void start() {
        passant.getNavigation().moveTo(cible.getX() + 0.5D, cible.getY(), cible.getZ() + 0.5D, 0.8D);
    }

    @Override
    public boolean canContinueToUse() {
        return !passant.getNavigation().isDone();
    }
}
