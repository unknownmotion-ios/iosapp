<p align="center">
  <img src="docs/logo.png" alt="Unknown Motion" width="160" height="160">
</p>

# Unknown Motion

Unknown Motion is a source-form motion graphics and video editor for iPhone, iPad, Android and desktop. This tree was
rebranded from the open-source [AbsentMotion](https://github.com/Comett1225/AbsentMotion) project after inspecting
`MakiMotion-iOS-2.2.0.ipa`.

The app includes an editable layer timeline, keyframes and easing, parametric shapes and paths, text and typography,
image/video/audio layers, masks, effects, transitions, presets, bundled fonts, stickers, sounds, import/export and a
Skia/Metal renderer. The editor is the same Kotlin/Compose code across platforms; only platform integration differs.

![Unknown Motion icon](docs/icon-1024.png)

## Read this first

- **Source provenance.** The supplied IPA identifies itself as Maki Motion 2.2.0. Its bundled notice says it is a modified
  version of AbsentMotion. No complete Maki Motion source repository was found, so this project starts from the public
  AbsentMotion 5.7.1 source at commit `52719de` and applies the Unknown Motion rebrand on top of it.
- **Not a byte-for-byte clone of the IPA.** Maki Motion 2.2.0 is newer than the public upstream snapshot. Its iOS 2.0–2.2
  additions, Google/Firebase sign-in, Maki-specific effect packs and other fork-only work are not in this tree. See
  [Reverse-engineering notes](docs/REVERSE_ENGINEERING.md) and the [Maki Motion delta checklist](docs/MAKIMOTION_DELTA.md).
- **Not compiled in this workspace.** This workspace is Windows and has no Xcode or iOS build toolchain. The source,
  project metadata and icon generator pass static checks; the iOS build must be run and signed on macOS with Xcode.
- **Network placeholders.** Old update, community and website hosts were replaced with `unknownmotion.invalid` or
  `your-org/UnknownMotion` placeholders. Account/update/community features that need those services are intentionally
  inactive until you point them at infrastructure you control.

## Build for iPhone and iPad

Requirements: macOS with Xcode and command-line tools, JDK 21, CMake, Ninja, Python 3 with Pillow, numpy and fontTools,
and roughly 15 GB free for the build. iOS 17 or newer is the upstream deployment target.

```sh
brew install openjdk@21 cmake ninja
export JAVA_HOME="$(/usr/libexec/java_home -v 21)"
python3 -m pip install --user Pillow numpy fontTools
chmod +x gradlew ios/build.sh ios/native/build.sh ios/gradlew
```

The repository does not ship the iOS Skia static libraries. Build them once for the simulator and once for the device as
described in [`ios/SPIKE.md`](ios/SPIKE.md) (sections “Building the prototype” and “Device build”). Then build the app:

```sh
# Simulator
AM_SKIA_LIBS=/absolute/path/to/skia/out/ios-simulator ios/build.sh iphonesimulator Debug

# Device
AM_SKIA_LIBS=/absolute/path/to/skia/out/ios-device ios/build.sh iphoneos Release
```

`ios/build.sh` first builds `AmEngine.framework`, then links the shared Kotlin/Compose code as `AmApp.framework`, and
finally runs `xcodebuild`. Without a signing file it produces an unsigned app and an IPA under `ios/build/`. To sign with
your team, create `ios/App/Signing.xcconfig` containing:

```text
DEVELOPMENT_TEAM = YOUR_TEAM_ID
```

Change `PRODUCT_BUNDLE_IDENTIFIER` in
[`ios/App/UnknownMotion.xcodeproj/project.pbxproj`](ios/App/UnknownMotion.xcodeproj/project.pbxproj) from
`app.unknownmotion.ios` to a bundle identifier registered to your team if it is not available.

The Xcode project is [`ios/App/UnknownMotion.xcodeproj`](ios/App/UnknownMotion.xcodeproj). The Swift host is small
(`App.swift` and `Native.swift`); essentially all editor UI lives in shared Kotlin. The build script runs two xcodebuild
passes so that the fresh Kotlin framework is picked up.

For Android, read [`docs/BUILD.md`](docs/BUILD.md) and [`android/README.md`](android/README.md). For desktop builds, each
platform folder has its own README; all use the same `shared/` sources.

## Rebrand footprint

| Item | Old | New |
| --- | --- | --- |
| Display name / product | AbsentMotion | Unknown Motion |
| Kotlin package | `app.absentmotion` | `app.unknownmotion` |
| iOS bundle id | `app.absentmotion.ios` | `app.unknownmotion.ios` |
| Android application id | `app.absentmotion` | `app.unknownmotion` |
| Native project file | `.absproj` | `.umproj` |
| Effect pack | `.abmfx` | `.umfx` |
| Backup | `.absbackup` | `.umbackup` |
| Icons | orange circular mark | white Anton `UM` on deep ink with mint motion bars |
| Version in this tree | 5.7.1 / 80 | 1.0.0 / 1 |

`.amproj` and scene XML remain accepted because they are interchange formats also used by other editors. The change is
present in source, paths, resources, native symbol names, tests, Android/iOS metadata and the icon generator. The
original `NOTICE` is kept intact and the upstream credit remains in the in-app notices, as the Apache-2.0 licence requires.

## Where to change things

| Area | Main location |
| --- | --- |
| iOS name, bundle id, orientations, icons | `ios/App/UnknownMotion.xcodeproj/`, `ios/App/UnknownMotion/Info.plist`, `ios/App/UnknownMotion/Assets.xcassets/` |
| Android name, icon, ids, manifest | `android/build.gradle.kts`, `android/src/main/AndroidManifest.xml`, `android/src/main/res/` |
| Colours and Compose theme | `shared/kotlin/app/unknownmotion/ui/theme/` |
| Home / project browser | `shared/kotlin/app/unknownmotion/ui/home/` |
| Editor screens and panels | `shared/kotlin/app/unknownmotion/ui/editor/` |
| Layer behaviour | `shared/kotlin/app/unknownmotion/editor/` |
| Effects catalogues and shaders | `shared/kotlin/app/unknownmotion/effects/`, `shared/cpp/` |
| Rendering and export | `shared/kotlin/app/unknownmotion/engine/`, `export/`, `shared/cpp/` |
| iOS Swift host / native bridge | `ios/App/UnknownMotion/*.swift`, `ios/src/`, `ios/native/` |
| Icons and logo | `tools/icon/make_icon.py`, `tools/icon/mark.svg`, `ios/icon.py` |
| Shared assets | `shared/assets/` |

After changing the icon generator, run from the repository root:

```sh
python3 tools/icon/make_icon.py
python3 ios/icon.py
```

More orientation is in [`CLAUDE.md`](CLAUDE.md) and [`docs/REBRANDING.md`](docs/REBRANDING.md).

## Tests and checks

Upstream checks are mostly JVM/C++ and live under `android/src/test`, `pc/src/test`, `shared/cpp` and `tools/check.sh`.
They were not run here because this host lacks the Android SDK, Skia build and Apple toolchain. On macOS after setup:

```sh
./gradlew :app:testFossDebugUnitTest
./gradlew -p ios :compileKotlinIosSimulatorArm64
```

## Licence and credit

Apache License 2.0. See [`LICENSE`](LICENSE), [`NOTICE`](NOTICE), [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md) and
[`docs/ICON_SOURCES.md`](docs/ICON_SOURCES.md). Unknown Motion is based on AbsentMotion by the AbsentMotion authors,
<https://github.com/Comett1225/AbsentMotion>. The upstream `NOTICE` must stay with redistributed builds and the credit
must remain visible in the app's licence/credits screen.
