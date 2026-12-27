# Unknown Motion rebrand map

This source tree started as a clean copy of `Comett1225/AbsentMotion` at commit `52719de` (version 5.7.1). The following
changes were applied mechanically and then reviewed.

## Text and identifiers

| From | To |
| --- | --- |
| `AbsentMotion` / `Absent Motion` | `UnknownMotion` / `Unknown Motion` |
| `absentmotion` / `absent_motion` | `unknownmotion` / `unknown_motion` |
| `ABSENTMOTION` / `ABSENT MOTION` | `UNKNOWNMOTION` / `UNKNOWN MOTION` |
| `absproj` | `umproj` |
| `abmfx` | `umfx` |
| `absbackup` | `umbackup` |

The replacement covers UTF-8 text files and file/directory names, including Kotlin packages, C++ JNI export names,
Swift symbols, Gradle settings, application ids, URL types, tests, docs and scripts. Binary fonts, images, models and
third-party submodule contents are untouched. Attribution files (`LICENSE`, `NOTICE`, `THIRD_PARTY_NOTICES.md`,
`LGPL_FILES.md`) were explicitly skipped.

## App identity

- Apple bundle id: `app.unknownmotion.ios`
- Apple background task id prefix: `app.unknownmotion.ios.export.*`
- Android namespace/application id: `app.unknownmotion` (test variants get the same suffixes as upstream)
- Display/product name: `Unknown Motion` in Xcode build settings; `UnknownMotion` where a space is not usable
- Version in `version.properties`: `1.0.0` / `1`; Xcode `MARKETING_VERSION`: `1.0.0`; build number stays `1`
- Own project extension: `.umproj`; own effect bundle: `.umfx`; backups: `.umbackup`
- Interchange/foreign formats kept: `.amproj`, scene XML, `.fla`, `.zip`, Adobe project files

## Icons

`tools/icon/make_icon.py` and `ios/icon.py` were rewritten. The new mark is a custom geometric wordmark:
white Anton `UM` over two mint strokes on a deep ink gradient. The generator writes:

- `docs/icon-1024.png` and `docs/logo.png`
- `ios/App/UnknownMotion/Assets.xcassets/AppIcon.appiconset/icon-1024*.png` (default, dark, tinted)
- Android adaptive icon foreground/background vectors
- Windows ICO, site favicons and store icon

Anton is already bundled under SIL OFL 1.1 (`shared/assets/fonts/Anton/OFL.txt`). The generator requires Pillow and
fontTools on the machine that regenerates icons; built icons are already present.

The brand-facing palette entries in `shared/kotlin/app/unknownmotion/ui/theme/Am.kt` were retuned to the mark's mint and
teal: bright `#37DCCB` on dark editor surfaces and deeper `#007269` on the light home/daylight surfaces. The previously
hard-coded orange in the Settings customization illustration was updated too. Other colours in user-selectable presets
and the colour swatches are deliberate app features and were not changed.

## Services and placeholders

The upstream tree hard-codes its public website, GitHub release feed, update checker, community index and Discord/bug
forms. Those were replaced with:

- `https://unknownmotion.invalid/...` — reserved `.invalid` domain; never resolves
- `github.com/your-org/UnknownMotion` — example repository slug for your own releases/community data

Search for `unknownmotion.invalid` and `your-org` to find every integration point. The main places are the shared
community/update constants and help/site documents. `.invalid` URLs fail safely. Cloud sign-in, community downloads,
update checks and remote effect fetch are not functional until you provide real infrastructure. The local editor,
project files, rendering and export do not depend on these services.

## Legacy Maki Motion IPA assets

The original Maki Motion IPA was inspected separately; its binary, assets and textual resources were **not** merged into
this project. Its bundled notice was useful evidence for choosing AbsentMotion as the source base. Its unique effect
packs and account integrations are not included.
