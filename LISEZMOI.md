# Les Passants (Forge 1.20.1)

## Compiler
1. Installer un JDK 17 (par ex. Eclipse Temurin 17).
2. Dans ce dossier : `gradlew.bat build` (Windows) ou `./gradlew build` (Linux/macOS).
   Le premier lancement télécharge Minecraft et Forge (plusieurs minutes).
3. Le mod est dans `build/libs/passants-1.20.1-1.0.0.jar` : à copier dans le dossier `mods`.

Pour tester sans installer : `gradlew.bat runClient`.

## Réglages
- `config/passants-common.toml` : quantité, bagarre/fuite, blocage des autres créatures, pseudos affichés.
- `config/passants_skins.txt` : pseudos ou UUID dont les skins sont utilisés.

## À savoir
- Les skins sont téléchargés petit à petit (environ un essai toutes les 1,5 s) : il faut Internet,
  et les premiers passants peuvent garder un skin par défaut quelques secondes.
- En créatif, les bagarreurs ne ripostent pas. En difficulté Paisible, leurs coups ne font aucun dégât.
- Serveur en `online-mode=false` : utiliser des UUID, la recherche par pseudo ne fonctionnera pas.
- Les skins viennent de vrais comptes, leur contenu n'est pas filtré.
