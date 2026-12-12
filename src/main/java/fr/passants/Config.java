package fr.passants;

import net.minecraftforge.common.ForgeConfigSpec;

/** Réglages, modifiables dans config/passants-common.toml */
public final class Config {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.IntValue MAXIMUM, INTERVALLE, GROUPE, SKINS_MAX;
    public static final ForgeConfigSpec.DoubleValue CHANCE_BAGARRE, BLOCAGE;
    public static final ForgeConfigSpec.BooleanValue NOMS, VARIANTES;
    // --- Compatibilité TACZ
    public static final ForgeConfigSpec.BooleanValue TACZ_ACTIF, TACZ_CLIC_DROIT;
    public static final ForgeConfigSpec.DoubleValue TACZ_CHANCE_ARME, TACZ_IMPRECISION, TACZ_PORTEE;
    public static final ForgeConfigSpec.IntValue TACZ_BALLES, TACZ_DUREE;
    public static final ForgeConfigSpec.ConfigValue<String> TACZ_ARME;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        MAXIMUM = b.comment("Nombre maximum de passants autour de chaque joueur (rayon de 128 blocs)")
                .defineInRange("maximumParJoueur", 60, 0, 500);
        INTERVALLE = b.comment("Délai entre deux tentatives d'apparition, en ticks (20 = 1 seconde)")
                .defineInRange("intervalle", 20, 1, 1200);
        GROUPE = b.comment("Taille maximale d'un groupe qui apparaît")
                .defineInRange("tailleGroupe", 6, 1, 20);
        BLOCAGE = b.comment("Part des apparitions naturelles d'autres créatures annulées en surface, le jour (0 à 1)")
                .defineInRange("blocageAutresCreatures", 0.4D, 0.0D, 1.0D);
        CHANCE_BAGARRE = b.comment("Proportion de passants qui se défendent (les autres fuient)")
                .defineInRange("chanceBagarre", 0.5D, 0.0D, 1.0D);
        NOMS = b.comment("Afficher le pseudo au-dessus de la tête")
                .define("afficherPseudos", true);
        VARIANTES = b.comment("Essayer aussi des variantes des pseudos (Lucas -> Lucas123, xLucas...)")
                .define("variantesDePseudos", true);
        SKINS_MAX = b.comment("Nombre maximum de skins différents chargés par session")
                .defineInRange("skinsMax", 2000, 1, 20000);
        b.push("tacz");
        TACZ_ACTIF = b.comment("Active les réactions aux armes du mod TACZ (sans effet si TACZ est absent)")
                .define("actif", true);
        TACZ_CLIC_DROIT = b.comment("true : il faut viser (clic droit) pour effrayer ; false : il suffit de tenir l'arme pointée")
                .define("exigerVisee", true);
        TACZ_PORTEE = b.comment("Distance maximale (en blocs) à laquelle on effraie un passant en le visant")
                .defineInRange("portee", 48.0D, 4.0D, 128.0D);
        TACZ_CHANCE_ARME = b.comment("Chance qu'un passant visé sorte une arme et réplique (0.05 = 5 %)")
                .defineInRange("chanceArme", 0.05D, 0.0D, 1.0D);
        TACZ_ARME = b.comment("Identifiant de l'arme sortie par les passants")
                .define("arme", "tacz:glock_17");
        TACZ_BALLES = b.comment("Balles dans le chargeur de l'arme du passant (il s'enfuit quand il n'en a plus)")
                .defineInRange("balles", 17, 1, 100);
        TACZ_IMPRECISION = b.comment("Imprécision de tir du passant, en degrés (plus c'est grand, plus il rate)")
                .defineInRange("imprecision", 4.0D, 0.0D, 30.0D);
        TACZ_DUREE = b.comment("Durée maximale pendant laquelle il garde l'arme sortie, en secondes")
                .defineInRange("dureeArme", 30, 5, 300);
        b.pop();
        SPEC = b.build();
    }

    private Config() {}
}
