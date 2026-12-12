package fr.passants;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.function.Supplier;

/**
 * Pont vers TACZ par réflexion : le mod fonctionne avec ou sans TACZ, et quelle que soit sa version
 * tant que ces quelques méthodes de son API existent. En cas de problème, l'intégration se coupe
 * toute seule (un message dans les logs) sans faire planter le jeu.
 */
public final class Tacz {
    private static final Logger LOG = LogUtils.getLogger();

    private static boolean initialise, disponible;
    private static Class<?> classeArme, classeOperateur;
    private static Method getVisee, dessiner, viser, tirer;
    private static Method creer, definirId, definirBalles, definirChambre, construire;

    public static boolean actif() {
        if (!initialise) {
            initialise = true;
            if (!Config.TACZ_ACTIF.get() || !ModList.get().isLoaded("tacz")) return false;
            try {
                classeArme = Class.forName("com.tacz.guns.api.item.IGun");
                classeOperateur = Class.forName("com.tacz.guns.api.entity.IGunOperator");
                Class<?> constructeur = Class.forName("com.tacz.guns.api.item.builder.GunItemBuilder");
                getVisee = classeOperateur.getMethod("getSynIsAiming");
                dessiner = classeOperateur.getMethod("draw", Supplier.class);
                viser = classeOperateur.getMethod("aim", boolean.class);
                tirer = classeOperateur.getMethod("shoot", Supplier.class, Supplier.class);
                creer = constructeur.getMethod("create");
                definirId = constructeur.getMethod("setId", ResourceLocation.class);
                definirBalles = constructeur.getMethod("setAmmoCount", int.class);
                definirChambre = constructeur.getMethod("setAmmoInBarrel", boolean.class);
                construire = constructeur.getMethod("build");
                disponible = true;
                LOG.info("[Passants] Intégration TACZ activée.");
            } catch (ReflectiveOperationException | LinkageError e) {
                LOG.warn("[Passants] Intégration TACZ impossible avec cette version de TACZ : {}", e.toString());
            }
        }
        return disponible;
    }

    private static void panne(Exception e) {
        disponible = false;
        LOG.warn("[Passants] Intégration TACZ désactivée suite à une erreur", e);
    }

    /** Le joueur tient une arme TACZ (et la épaule, si la config l'exige). */
    public static boolean enJoue(Player joueur) {
        if (!actif() || !classeArme.isInstance(joueur.getMainHandItem().getItem())) return false;
        if (!Config.TACZ_CLIC_DROIT.get()) return true;
        try {
            return (boolean) getVisee.invoke(joueur);
        } catch (ReflectiveOperationException | ClassCastException e) {
            panne(e);
            return false;
        }
    }

    /** Fabrique l'arme (chargée) que sortent les passants, ou null si elle est introuvable. */
    @Nullable
    public static ItemStack creerArme() {
        if (!actif()) return null;
        ResourceLocation id = ResourceLocation.tryParse(Config.TACZ_ARME.get());
        if (id == null) return null;
        try {
            Object b = creer.invoke(null);
            b = definirId.invoke(b, id);
            b = definirBalles.invoke(b, Config.TACZ_BALLES.get());
            b = definirChambre.invoke(b, true);
            ItemStack arme = (ItemStack) construire.invoke(b);
            return arme.isEmpty() ? null : arme;
        } catch (ReflectiveOperationException | ClassCastException e) {
            panne(e);
            return null;
        }
    }

    /** Le tireur sort l'arme qu'il a en main principale. */
    public static void sortir(LivingEntity tireur) {
        if (!actif()) return;
        try {
            Supplier<ItemStack> arme = tireur::getMainHandItem;
            dessiner.invoke(tireur, arme);
        } catch (ReflectiveOperationException e) {
            panne(e);
        }
    }

    public static void viser(LivingEntity tireur, boolean oui) {
        if (!actif()) return;
        try {
            viser.invoke(tireur, oui);
        } catch (ReflectiveOperationException e) {
            panne(e);
        }
    }

    /** Tire dans la direction donnée (degrés). Renvoie le résultat de TACZ : SUCCESS, NO_AMMO, COOL_DOWN... */
    public static String tirer(LivingEntity tireur, float pitch, float yaw) {
        if (!actif()) return "INDISPONIBLE";
        try {
            Supplier<Float> p = () -> pitch;
            Supplier<Float> y = () -> yaw;
            return ((Enum<?>) tirer.invoke(tireur, p, y)).name();
        } catch (ReflectiveOperationException | ClassCastException e) {
            panne(e);
            return "INDISPONIBLE";
        }
    }

    private Tacz() {}
}
