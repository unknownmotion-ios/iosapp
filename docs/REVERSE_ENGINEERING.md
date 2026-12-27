# Reverse-engineering notes: MakiMotion-iOS-2.2.0.ipa

## Target fingerprint

| Fact | Observed value |
| --- | --- |
| Input | `MakiMotion-iOS-2.2.0.ipa` |
| SHA-256 | `ffb3444d351a6f426fe0e0d1e28ed48673eb50439f55db55c0f1e3091cbc0ffe` |
| Size | 232,993,327 bytes |
| ZIP entries | 12,919 (12,682 files, 238 directories, 0 symlinks) |
| Extracted payload | 12,681 files, 382,529,964 bytes |
| Bundle | `Payload/MakiMotion.app` |
| Display name | `MakiMotion` |
| Bundle id | `app.makimotion.ios` |
| Version | `2.2.0` (build `1611`) |
| Minimum iOS | 16.0 |
| Built with | Xcode 27.2 / iPhoneOS 27.2 SDK, arm64 |
| Signing/entitlements | Not evaluated |

Evidence: REA archive inventory for the IPA (`ev_0bd2281c…` and summary `ev_76dbe939…`), Python ZIP inventory, Mach-O
header/symbol parser in the working analysis folder, and `Info.plist`.

## Binary composition

| Binary | Size | What it is |
| --- | ---: | --- |
| `MakiMotion` | 23,275,440 | arm64 Mach-O app host; links SwiftUI, UIKit, Firebase, GoogleSignIn, AppAuth and the two app frameworks; 5,814 symbols, 3,930 defined |
| `Frameworks/AmApp.framework/AmApp` | 98,215,928 | Kotlin/Native + Compose Multiplatform application and shared editor; 5,199 symbols, 4,166 defined, 3,040 Objective-C class exports |
| `Frameworks/AmEngine.framework/AmEngine` | 29,231,576 | C++ renderer/media/AI engine; 972 symbols, 179 defined; Metal, CoreVideo, VideoToolbox, CoreML, Vision, Accelerate |

The AmApp binary's exported classes include `AmAppActivityManager`, `AmAppAccessManager`, Compose/Skia symbols and
Kotlin runtime names. AmEngine exports `Java_app_makimotion_ai_AiNative_nativeForward`, `nativeInpaint`,
`nativeInterpolate`, `nativeUpscale`, tracker/caption/noise-reduction bridges and video/export code. Neither binary is
stripped of its public Objective-C/Swift/Kotlin-facing symbol names, but local code is compiled machine code.

There are no app source trees, source maps, Flutter/Dart snapshots, React Native/Hermes bundles or web-app bundles in
the IPA. The only executable-like script resources are `assets/maki/pagewatch.js` (a 224-line WebKit media sniffer) and
`assets/downloader/am_dl.py`. The 8,412 HTML files are bundled help pages; most of the remaining payload is media,
fonts, effect definitions, ML models and localized strings.

## Strong source lead found inside the IPA

`assets/licenses.txt` contains an unmodified-style project notice:

> Maki Motion  
> A modified version of AbsentMotion. Changes: name, icon, colours, app id and the effects listed in
> tools/maki/effects.py.
>
> AbsentMotion  
> Copyright 2026 The AbsentMotion authors  
> Based on AbsentMotion by the AbsentMotion authors, https://github.com/Comett1225/AbsentMotion

The public upstream repository is Apache-2.0, includes iOS source (`ios/`, shared Kotlin, C++ engine) and exposes the
same app framework names (`AmApp`, `AmEngine`) and architecture. It is the closest complete, buildable source base
available without decompiling tens of megabytes of Kotlin/Native/C++.

## What was actually used

1. Read IPA structure and `Info.plist`; extracted the bundle and checksummed the original.
2. Parsed all three arm64 Mach-O load commands, dependencies and symbol tables to establish the runtime stack.
3. Inspected representative binary strings, exported class names and bundled metadata.
4. Found the AbsentMotion notice inside `assets/licenses.txt`.
5. Cloned `Comett1225/AbsentMotion` at commit `52719de` (`version.properties` = 5.7.1 / 80) and compared the iOS layout.
6. Copied that source, rebranded it to Unknown Motion, initialized its submodules, replaced icons and project identity.

No Maki Motion binary was executed. No app code was copied from the IPA into this tree. The IPA and extraction remain in
`work/original-bundle` beside this project.

## Known fidelity gap

Maki Motion 2.2.0 is **newer** than the public AbsentMotion snapshot. Evidence inside the IPA:

- `assets/whats-new/` contains `5.8.0.md`, `5.8.1.md` and iOS `2.0.0.md`–`2.2.0.md`, while upstream has version 5.7.1.
- IPA-only modules/features referenced by its resources include Firebase/Google sign-in, a Maki-specific account tab,
  more bundled effect packs, and iOS 2.2 render caching/export-preview improvements.
- Its Kotlin/Native package is `app.makimotion`; its own extension is `.makiproj`; effect pack extension remains `.abmfx`.
- No public repository for the fork was located from the IPA or public repository search.

This tree therefore preserves the upstream feature set as the base and does **not** claim parity with the IPA's newer
features. Porting a documented feature is normal app development from here; it is not required to make the rebranded
source compile.

## Verification boundary

The analysis host is Windows. It can extract and statically inspect the IPA, but cannot run iOS, link Apple frameworks,
run Kotlin/Native Apple targets, or sign the result. No claim of a successful iOS compile or device launch is made.
The upstream build sequence is documented in `ios/SPIKE.md`; the fork-specific changes are listed in
`docs/REBRANDING.md`.
