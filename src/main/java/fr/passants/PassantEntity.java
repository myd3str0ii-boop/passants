package fr.passants;

import com.mojang.authlib.GameProfile;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

import javax.annotation.Nullable;

public class PassantEntity extends PathfinderMob {
    private static final EntityDataAccessor<CompoundTag> PROFIL =
            SynchedEntityData.defineId(PassantEntity.class, EntityDataSerializers.COMPOUND_TAG);

    @Nullable
    private GameProfile profil;
    private boolean bagarreur;
    private int dernierCoup;

    public PassantEntity(EntityType<? extends PassantEntity> type, Level level) {
        super(type, level);
        ((GroundPathNavigation) getNavigation()).setCanOpenDoors(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.28D)
                .add(Attributes.ATTACK_DAMAGE, 1.5D)
                .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new OpenDoorGoal(this, true)); // ouvre puis referme
        goalSelector.addGoal(2, new FuirGoal(this));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.2D, true) {
            @Override
            public boolean canUse() {
                return bagarreur && super.canUse();
            }
        });
        goalSelector.addGoal(5, new PasserPorteGoal(this));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        targetSelector.addGoal(1, new HurtByTargetGoal(this) {
            @Override
            public boolean canUse() {
                return bagarreur && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                // Se calme 15 secondes après le dernier coup reçu.
                return tickCount - dernierCoup < 300 && super.canContinueToUse();
            }
        });
    }

    public boolean estBagarreur() {
        return bagarreur;
    }

    @Nullable
    public GameProfile getProfil() {
        return profil;
    }

    private void setProfil(GameProfile p) {
        entityData.set(PROFIL, NbtUtils.writeGameProfile(new CompoundTag(), p));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(PROFIL, new CompoundTag());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> cle) {
        super.onSyncedDataUpdated(cle);
        if (PROFIL.equals(cle)) {
            CompoundTag tag = entityData.get(PROFIL);
            profil = tag.isEmpty() ? null : NbtUtils.readGameProfile(tag);
        }
    }

    @Override
    @Nullable
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulte, MobSpawnType type,
                                        @Nullable SpawnGroupData groupe, @Nullable CompoundTag tag) {
        bagarreur = random.nextDouble() < Config.CHANCE_BAGARRE.get();
        GameProfile p = Skins.prendre(random);
        if (p != null) setProfil(p);
        return super.finalizeSpawn(level, difficulte, type, groupe, tag);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        // Skin pas encore disponible à l'apparition : on réessaie toutes les 2 secondes.
        if (profil == null && tickCount % 40 == 0) {
            GameProfile p = Skins.prendre(random);
            if (p != null) setProfil(p);
        }
    }

    @Override
    public void aiStep() {
        updateSwingTime(); // animation du coup de poing
        super.aiStep();
    }

    @Override
    public boolean hurt(DamageSource source, float degats) {
        boolean touche = super.hurt(source, degats);
        if (touche && source.getEntity() instanceof LivingEntity) dernierCoup = tickCount;
        return touche;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Bagarreur", bagarreur);
        if (profil != null) tag.put("Profil", NbtUtils.writeGameProfile(new CompoundTag(), profil));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        bagarreur = tag.getBoolean("Bagarreur");
        if (tag.contains("Profil", Tag.TAG_COMPOUND)) {
            GameProfile p = NbtUtils.readGameProfile(tag.getCompound("Profil"));
            if (p != null) {
                setProfil(p);
                Skins.memoriser(p);
            }
        }
    }

    @Override
    protected Component getTypeName() {
        return profil != null && profil.getName() != null ? Component.literal(profil.getName()) : super.getTypeName();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PLAYER_DEATH;
    }
}
