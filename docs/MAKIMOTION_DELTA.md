# Maki Motion 2.2.0 changes not present in this source base

The IPA's notice says Maki Motion is a modified AbsentMotion and is itself Apache-2.0. Its release notes and bundled
resources show that it is ahead of the public AbsentMotion 5.7.1 snapshot used here. These are the visible deltas, kept
as a porting checklist rather than silently claiming they were recovered.

## iOS release notes in the IPA

| Version | Documented changes |
| --- | --- |
| 2.2.0 | Skips redrawing identical export frames; more accurate export-time estimate; “Keep working” while exporting; rebuilt pre-render; in-library video playback and invalid-file handling; two-way Text Blips; longer scrolling text boxes; click/audio fixes; save project on interruption; timeline-scrubbing sound setting |
| 2.1.0 | Account-backed projects and Google Drive storage; free-up-space; downloader sites; XML export for Alight Motion and QR project codes; CapCut/After Effects/Blurrr layouts; Transform, Bubble and Clone Stamp effects; 347 stickers and 49 sounds; 32-bit Android build |
| 2.0.0 | New logo/home animations/AI screens; home project groups; Community tab; faster exports and startup; smoother same-length render cache; audio fixes; 3D model formats and camera/face tracking; AI scene split, best moments; S-Shake and ~21 effects; more transitions; dashed outlines; saved graphs; Time Remap panel; in-editor Library/Pinterest view; Premiere Pro import; improved After Effects import; tutorials |

The IPA also bundles `5.8.0` (optimize mode, green default theme, home/menu animations, editor redesign) and `5.8.1`
(effect translations, AI download retry), newer than upstream 5.7.1.

## Structural observations

- `AmApp` exposes Maki-only families such as account/activity/access classes and the related use cases; they are compiled
  Kotlin/Native and have no source in this tree.
- `assets/effect-packs.json` lists Maki-specific effect collections (`Toji Motion`, `Ultra Motion`, Maki classic packs)
  adapted for the iOS renderer. Those definitions and media were not copied.
- `assets/maki/account.json`, `community.json`, `designer.bin` and `scenes.bin` support Maki's account/community/designer
  views. They are not used by this rebrand.
- The IPA bundles Firebase Auth/Core, Google Sign-In and AppAuth plus `GoogleService-Info.plist`. This tree has no
  Firebase/Google project credentials and no account UI. Do not reuse the IPA's keys or project for your own app.
- `assets/help/` contains 8,412 localized help pages and `assets/effects/i18n/` has localized effect descriptions.
  They are useful for wording/screens, not compiled behavior.
- `assets/downloader/pagewatch.js` and `am_dl.py` are media-site integration helpers. They were inspected and left out
  of the rebrand; adding site downloaders may raise terms-of-service issues and is not needed for local editing.
- The Maki icon, logo, cover art, loading animations and color scheme are distinct branding. Unknown Motion uses a new
  geometric `UM` icon instead.

## Suggested porting order

1. Build and sign this upstream-derived app first on a Mac.
2. Pick one product behavior from the table and port it from the current upstream source if it has since been published;
   otherwise implement it against the shared editor/Renderer APIs.
3. If account/cloud features are wanted, create your own Firebase/Google configuration, bundle id and storage rules,
   then add authentication/upload code. Do not ship Maki's credentials or server endpoints.
4. Keep `NOTICE`, the Apache-2.0 licence and the AbsentMotion credit in the credits screen.
