package fr.passants;

import com.google.common.collect.Iterables;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.logging.LogUtils;
import net.minecraft.Util;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Pattern;

/** Récupère petit à petit de vrais skins de joueurs auprès de Mojang. Utilisé sur le thread serveur. */
public final class Skins {
    private static final Logger LOG = LogUtils.getLogger();
    private static final Pattern UUID_RE = Pattern.compile(
            "[0-9a-fA-F]{8}-?[0-9a-fA-F]{4}-?[0-9a-fA-F]{4}-?[0-9a-fA-F]{4}-?[0-9a-fA-F]{12}");
    private static final String[] SUFFIXES = {"_", "1", "7", "01", "12", "13", "21", "42", "69", "77", "99",
            "123", "007", "2000", "2005", "2010", "YT", "_FR", "MC", "TV", "Pro"};

    private static final List<GameProfile> TOUS = new ArrayList<>();
    private static final Deque<GameProfile> NEUFS = new ArrayDeque<>();
    private static final Set<UUID> CONNUS = new HashSet<>();
    private static final List<String> SOURCES = new ArrayList<>();

    /** Lit config/passants_skins.txt (créé au premier lancement). */
    static void charger() {
        TOUS.clear();
        NEUFS.clear();
        CONNUS.clear();
        SOURCES.clear();
        Path fichier = FMLPaths.CONFIGDIR.get().resolve("passants_skins.txt");
        try {
            if (!Files.exists(fichier)) {
                try (InputStream in = Skins.class.getResourceAsStream("/passants_skins.txt")) {
                    Files.copy(Objects.requireNonNull(in), fichier);
                }
            }
            for (String ligne : Files.readAllLines(fichier, StandardCharsets.UTF_8)) {
                if (ligne.startsWith("#")) continue;
                for (String mot : ligne.trim().split("[\\s,;]+")) {
                    if (!mot.isEmpty()) SOURCES.add(mot);
                }
            }
        } catch (IOException e) {
            LOG.error("Impossible de lire {}", fichier, e);
        }
    }

    /** Lance une recherche de skin (la requête réseau se fait en arrière-plan). */
    static void chercher(MinecraftServer serveur, RandomSource alea) {
        if (SOURCES.isEmpty() || TOUS.size() >= Config.SKINS_MAX.get()) return;
        String choix = SOURCES.get(alea.nextInt(SOURCES.size()));

        if (UUID_RE.matcher(choix).matches()) {
            UUID id = UUID.fromString(choix.replace("-", "")
                    .replaceFirst("(.{8})(.{4})(.{4})(.{4})(.{12})", "$1-$2-$3-$4-$5"));
            Util.backgroundExecutor().execute(() -> {
                GameProfile p = serveur.getSessionService().fillProfileProperties(new GameProfile(id, null), true);
                serveur.execute(() -> ajouter(p));
            });
            return;
        }

        if (Config.VARIANTES.get() && alea.nextBoolean()) {
            String variante = alea.nextInt(8) == 0 ? "x" + choix : choix + SUFFIXES[alea.nextInt(SUFFIXES.length)];
            if (variante.length() <= 16) choix = variante;
        }
        // En solo, la réponse arrive sur le thread client : on revient sur le thread serveur.
        SkullBlockEntity.updateGameprofile(new GameProfile(null, choix), p -> serveur.execute(() -> ajouter(p)));
    }

    private static void ajouter(@Nullable GameProfile p) {
        if (p != null && p.getId() != null && p.getName() != null && aUnSkin(p) && CONNUS.add(p.getId())) {
            TOUS.add(p);
            NEUFS.add(p);
        }
    }

    /** Écarte les comptes qui n'ont que le skin par défaut. */
    private static boolean aUnSkin(GameProfile p) {
        Property textures = Iterables.getFirst(p.getProperties().get("textures"), null);
        if (textures == null) return false;
        try {
            String json = new String(Base64.getDecoder().decode(textures.getValue()), StandardCharsets.UTF_8);
            return json.contains("\"SKIN\"");
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /** Mémorise le skin d'un passant rechargé depuis la sauvegarde. */
    static void memoriser(GameProfile p) {
        if (p.getId() != null && CONNUS.add(p.getId())) TOUS.add(p);
    }

    /** Les skins jamais utilisés passent en premier ; null tant que le choix est trop pauvre. */
    @Nullable
    static GameProfile prendre(RandomSource alea) {
        GameProfile neuf = NEUFS.poll();
        if (neuf != null) return neuf;
        return TOUS.size() >= 40 ? TOUS.get(alea.nextInt(TOUS.size())) : null;
    }

    private Skins() {}
}
