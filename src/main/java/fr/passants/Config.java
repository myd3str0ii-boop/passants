package fr.passants;

import net.minecraftforge.common.ForgeConfigSpec;

/** Réglages, modifiables dans config/passants-common.toml */
public final class Config {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.IntValue MAXIMUM, INTERVALLE, GROUPE, SKINS_MAX;
    public static final ForgeConfigSpec.DoubleValue CHANCE_BAGARRE, BLOCAGE;
    public static final ForgeConfigSpec.BooleanValue NOMS, VARIANTES;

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
        SPEC = b.build();
    }

    private Config() {}
}
