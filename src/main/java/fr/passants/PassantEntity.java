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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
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

    // --- Réactions aux armes (TACZ)
    @Nullable
    private ServerPlayer menace;
    private int derniereVisee = -1000;
    private int peurJusqua;
    private boolean arme;
    private int finArme;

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
        goalSelector.addGoal(2, new TirerGoal(this));
        goalSelector.addGoal(2, new FuirGoal(this));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.2D, true) {
            @Override
            public boolean canUse() {
                return bagarreur && !arme && super.canUse();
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

    public boolean estArme() {
        return arme;
    }

    /** La personne sur qui tire ce passant armé, ou null. */
    @Nullable
    public LivingEntity cibleDeTir() {
        if (!arme || menace == null || menace.isRemoved() || !menace.isAlive() || menace.isSpectator()
                || distanceToSqr(menace) > 64.0D * 64.0D) {
            return null;
        }
        return menace;
    }

    /** De qui ce passant doit-il s'éloigner en ce moment ? (null = de personne) */
    @Nullable
    public LivingEntity sourceDeFrayeur() {
        if (arme) return null;
        if (menace != null && !menace.isRemoved() && menace.isAlive() && tickCount < peurJusqua) return menace;
        LivingEntity agresseur = getLastHurtByMob();
        if (agresseur != null && !(bagarreur && getHealth() > 6.0F)) return agresseur;
        return null;
    }

    /** Appelé quand un joueur arme au poing le tient en joue. */
    public void estVise(ServerPlayer joueur) {
        boolean nouvelle = tickCount - derniereVisee > 40;
        derniereVisee = tickCount;
        if (arme) {
            menace = joueur;
            return;
        }
        if (nouvelle && random.nextDouble() < Config.TACZ_CHANCE_ARME.get() && sortirArme(joueur)) return;

        menace = joueur;
        peurJusqua = tickCount + 160; // 8 s de fuite, prolongées tant qu'on le vise
        if (nouvelle) {
            Vec3 refuge = DefaultRandomPos.getPosAway(this, 20, 7, joueur.position());
            if (refuge != null) getNavigation().moveTo(refuge.x, refuge.y, refuge.z, 1.4D);
        }
    }

    private boolean sortirArme(ServerPlayer joueur) {
        ItemStack pistolet = Tacz.creerArme();
        if (pistolet == null) return false;
        setItemSlot(EquipmentSlot.MAINHAND, pistolet);
        setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        arme = true;
        menace = joueur;
        finArme = tickCount + Config.TACZ_DUREE.get() * 20;
        getNavigation().stop();
        Tacz.sortir(this);
        return true;
    }

    /** Range l'arme ; si fuir est vrai, le passant s'enfuit ensuite (plus de balles, par exemple). */
    public void rangerArme(boolean fuir) {
        if (!arme) return;
        arme = false;
        Tacz.viser(this, false);
        setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        if (fuir && menace != null) {
            peurJusqua = tickCount + 200;
        } else {
            menace = null;
        }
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
        if (arme && (tickCount > finArme || cibleDeTir() == null)) {
            rangerArme(false);
        } else if (!arme && tickCount % 20 == 0 && !getMainHandItem().isEmpty()) {
            setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY); // arme restée en main après un rechargement
        }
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
