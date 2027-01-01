# Papirus Adaptive

**English** | [Français](README.fr.md)

[Papirus](https://github.com/PapirusDevelopmentTeam/papirus-icon-theme) icons as Android **adaptive icons**: the shape (circle, squircle, rounded square…) follows your launcher.

![Preview](preview.png)

<p>
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1_home.png" alt="Home screen with the pack applied" width="30%">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2_icons.png" alt="Icon list in the app" width="30%">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3_shapes.png" alt="The same icons in several shapes" width="30%">
</p>

- **3,639 adaptive icons**, 1,532 of them imported from [papirus_icons](https://github.com/PapirusDevelopmentTeam/papirus_icons) and converted to the adaptive style
- 4,823 supported activities
- Dynamic clocks, and calendars that show today's date (Google Calendar, Fossify Calendar, Etar and others)
- English and French interface
- Android 8.0 and later
- No ads, no tracking, no in-app purchases, no permissions

## Install

You need a launcher that supports icon packs.

Download the APK from the [Releases](../../releases/latest), install it, then open the **Apply** tab, or pick “Papirus Adaptive” as the icon pack in your launcher's settings. Lawnchair, Nova, Smart Launcher and ADW can be set up directly from the app.

The application ID is `io.github.nikoleos.papirusadaptive`: it installs alongside the old version (`osmanonurkoc.papirus`) and does not update it.

The **Missing** tab lists your apps that have no icon yet, ready to be shared in the [discussions](../../discussions).

## Questions and ideas

Ask questions, suggest icons or show your home screen in the [discussions](../../discussions). For a bug, open an [issue](../../issues). English and French are both welcome.

A calendar icon stuck on one day? Icons picked by hand in the launcher do not change: go back to the pack's default icon.

## Support the project

Donations go to Sophonia, Nikoleos's company, which maintains this version. They are not passed on to the original author or the Papirus team: **[ko-fi.com/nikoleos](https://ko-fi.com/nikoleos)**

## Build

JDK 17+ and Android SDK 37.2:

```sh
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest   # really loads every icon
```

For a signed build, create `keystore.properties` at the root (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`), or set `KEYSTORE_FILE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD`.

## Import new icons from papirus_icons

```sh
pip install -r tools/requirements.txt
git clone --depth 1 https://github.com/PapirusDevelopmentTeam/papirus_icons.git ../papirus_icons
python tools/import_papirus.py ../papirus_icons
python tools/check_pack.py
```

The import only adds: an app that already has an icon keeps it. `tools/adaptive.py` splits each SVG into two layers: the plate becomes a full-bleed background and the glyph becomes the foreground. Icons without a plate are scaled down onto a plain background.

## Credits and licenses

- Fork of [Papirus Adaptive](https://github.com/osmanonurkoc/papirusadaptive) by Osman Onur Koç, under [GPL-3.0](LICENSE).
- Imported icons: [papirus_icons](https://github.com/PapirusDevelopmentTeam/papirus_icons) by the Papirus Development Team, under [Apache-2.0](LICENSES/Apache-2.0-papirus_icons.txt) ([authors](LICENSES/AUTHORS-papirus_icons.txt)). They were modified: split into layers and reframed.
- Glyphs of the Share, Rate and Support buttons: [Material Design Icons](https://github.com/Templarian/MaterialDesign) by Pictogrammers, under Apache-2.0.
- The whole is distributed under GPL-3.0.

Logos belong to their respective owners, who have neither endorsed nor sponsored this project.
