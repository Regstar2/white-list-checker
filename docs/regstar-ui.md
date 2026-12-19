# Regstar UI dependencies

The Kotlin files under `app/src/main/java/io/github/regstar2/designsystem` are based on a snapshot of the Android Compose sources from Regstar2/design-system v1.3.0 (d469c6a). RegstarTabs uses intrinsic column width so the selection indicator stays visible inside a horizontally scrolling row. RegstarButton accepts an optional leading icon for the support action. Preserve these local changes when updating. Update all three files together from packages/android/regstar-compose/src/main/kotlin/io/github/regstar2/designsystem. Do not edit generated tokens by hand.

The app theme maps additional Material 3 surface and status roles to the Regstar palette. Theme selection follows the existing user preference.

Inter is bundled locally. Static instances were generated with fontTools from the Google Fonts [Inter variable font](https://github.com/google/fonts/tree/main/ofl/inter) at optical size 14 and weights 400, 500, 600 and 700. The SIL Open Font License is included in app/src/main/res/raw/inter_ofl.txt.
