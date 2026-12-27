# Unknown Motion for iOS

Open `App/UnknownMotion.xcodeproj` on macOS after building the two binary frameworks. The SwiftUI host is in
`App/UnknownMotion`; the editor is the shared Kotlin/Compose code linked into `AmApp.framework`.

1. Install Xcode, command-line tools, JDK 21, CMake, Ninja and Python packages (`Pillow`, `numpy`, `fontTools`).
2. Follow `SPIKE.md` to build Skia for `iphonesimulator` and/or `iphoneos`. It is not committed to this repository.
3. Set `AM_SKIA_LIBS` to the Skia output directory.
4. Run `../ios/build.sh iphonesimulator Debug` or `../ios/build.sh iphoneos Release` from the repository root.
5. For a signed build, create `App/Signing.xcconfig` with `DEVELOPMENT_TEAM = YOUR_TEAM_ID`. Change
   `PRODUCT_BUNDLE_IDENTIFIER` in the project if `app.unknownmotion.ios` is already taken.

The first build creates `build/`; it is ignored. The device build creates `build/UnknownMotion.ipa` when unsigned.
The app icon generator is `icon.py`, which imports `../tools/icon/make_icon.py`.

This host has not compiled the project: the analysis workspace was Windows. Treat the first macOS build as the first
compile of the rebrand.

## Build on GitHub instead of a Mac

`.github/workflows/ios.yml` builds the unsigned `UnknownMotion.ipa` on a macOS runner. Once it is on the default branch of your
own repository, open Actions > ios > Run workflow, then download the artifact from the finished run. The first run also builds
Skia and is much slower than later ones, which reuse the cached copy. Sign the IPA with your own Apple ID (see "Installing on the
iPad" in `SPIKE.md`) before installing it.

On a Mac, `ios/skia.sh iphoneos` (or `iphonesimulator`) replaces the manual Skia steps and prints the folder for `AM_SKIA_LIBS`.
