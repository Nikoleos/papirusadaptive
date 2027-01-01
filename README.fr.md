# Papirus Adaptive

[English](README.md) | **Français**

Les icônes [Papirus](https://github.com/PapirusDevelopmentTeam/papirus-icon-theme) en **icônes adaptatives** Android : la forme (cercle, squircle, carré arrondi…) suit celle de ton lanceur.

![Aperçu](preview.png)

<p>
  <img src="fastlane/metadata/android/fr-FR/images/phoneScreenshots/1_home.png" alt="Écran d'accueil avec le pack appliqué" width="30%">
  <img src="fastlane/metadata/android/fr-FR/images/phoneScreenshots/2_icons.png" alt="Liste des icônes dans l'app" width="30%">
  <img src="fastlane/metadata/android/fr-FR/images/phoneScreenshots/3_shapes.png" alt="Les mêmes icônes dans plusieurs formes" width="30%">
</p>

- **3 639 icônes adaptatives**, dont 1 532 importées de [papirus_icons](https://github.com/PapirusDevelopmentTeam/papirus_icons) et converties au style adaptatif
- 4 823 activités reconnues
- Horloges dynamiques, et calendriers à la date du jour (Google Agenda, Fossify Calendar, Etar et d'autres)
- Interface en français et en anglais
- Android 8.0 et plus
- Sans publicité, sans pistage, sans achat intégré, sans permission

## Installer

Il te faut un lanceur compatible avec les packs d'icônes.

Télécharge l'APK dans les [Releases](../../releases/latest), installe-le, puis ouvre l'onglet **Appliquer**, ou choisis « Papirus Adaptive » comme pack d'icônes dans les réglages de ton lanceur. Lawnchair, Nova, Smart Launcher et ADW peuvent être réglés directement depuis l'app.

L'identifiant de l'app est `io.github.nikoleos.papirusadaptive` : elle s'installe à côté de l'ancienne version (`osmanonurkoc.papirus`), qu'elle ne met pas à jour.

L'onglet **Absentes** liste tes applications sans icône, prêtes à être partagées dans les [discussions](../../discussions).

## Questions et idées

Pose tes questions, propose des icônes ou montre ton écran d'accueil dans les [discussions](../../discussions). Pour un bug, ouvre une [issue](../../issues). Le français et l'anglais sont les bienvenus.

Une icône de calendrier reste bloquée sur un jour ? Une icône choisie à la main dans le lanceur ne change pas : remets l'icône par défaut du pack.

## Soutenir le projet

Les dons sont reçus par Sophonia, l'entreprise de Nikoleos, qui maintient cette version. Ils ne sont pas reversés à l'auteur d'origine ni à l'équipe Papirus : **[ko-fi.com/nikoleos](https://ko-fi.com/nikoleos)**

## Compiler

JDK 17+ et SDK Android 37.2 :

```sh
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest   # charge réellement chaque icône
```

Pour une version signée, crée `keystore.properties` à la racine (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`), ou définis `KEYSTORE_FILE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.

## Importer les nouvelles icônes de papirus_icons

```sh
pip install -r tools/requirements.txt
git clone --depth 1 https://github.com/PapirusDevelopmentTeam/papirus_icons.git ../papirus_icons
python tools/import_papirus.py ../papirus_icons
python tools/check_pack.py
```

L'import est purement additif : une app qui a déjà son icône la garde. `tools/adaptive.py` sépare chaque SVG en deux couches : la plaque devient un fond pleine surface et le glyphe devient le premier plan. Les icônes sans plaque sont réduites sur un fond uni.

## Crédits et licences

- Fork de [Papirus Adaptive](https://github.com/osmanonurkoc/papirusadaptive) d'Osman Onur Koç, sous [GPL-3.0](LICENSE).
- Icônes importées : [papirus_icons](https://github.com/PapirusDevelopmentTeam/papirus_icons) de la Papirus Development Team, sous [Apache-2.0](LICENSES/Apache-2.0-papirus_icons.txt) ([auteurs](LICENSES/AUTHORS-papirus_icons.txt)). Elles ont été modifiées : séparées en couches et recadrées.
- Pictogrammes des boutons Partager, Noter et Soutenir : [Material Design Icons](https://github.com/Templarian/MaterialDesign) de Pictogrammers, sous Apache-2.0.
- L'ensemble est distribué sous GPL-3.0.

Les logos appartiennent à leurs propriétaires respectifs, qui n'ont ni approuvé ni parrainé ce projet.
