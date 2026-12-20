# Art of War: High Seas

Play display name: **Art of War: High Seas** (repo: `wind-and-broadside`, package: `com.happypuppy.windandbroadside`).

16-bit libGDX (Kotlin) Age of Sail naval strategy, tactical broadside sailing, and cutaway deck-boarding spiritual successor to *The Ancient Art of War at Sea* (1987, Evryware / Broderbund), built for Android phones.

## Heritage & Three-Scale Naval Warfare

*The Ancient Art of War at Sea* pioneered continuous real-time Age of Sail strategy across three connected scales:

1. **Strategic Nautical Chart:** Command up to 3-ship squadrons (`Frigate`, `Ship of the Line`, `Flagship`), plot courses around draft-scaled shoal and reef hazards, escort `0.75x` Frigate-speed AI `Merchant Ships` feeding Repair & Supply Ports, raid hostile convoys to starve enemy harbors, and seize the Black Crown. Zero mid-campaign ship construction: growing your fleet requires capturing enemy vessels intact via boarding.
2. **Top-Down Tactical Sailing & Broadsides:** Steer with a color-coded **Touch-Vector Steering Arc** (`Green` optimal beam/broad reach, `Amber` close-hauled, `Red` **"in irons"** no-sail stall zone), step `FURL / BATTLE / FULL` sails with realistic inertia, cycle `ROUND / CHAIN / GRAPE` shot to cripple Hull, Sails, or Crew, cross the enemy's T (`1.45x` raking bonus), and engage **Grapple / Board** approach assist.
3. **Side-View Cutaway Deck Boarding:** Command **Sailors** (cutlass melee) and **Marines** (musket volleys) across five connected cutaway deck zones (`RAILING`, `MAIN DECK`, `QUARTERDECK`, `POOP DECK`, `RIGGING`) using `CHARGE`, `HOLD`, `VOLLEY`, `RETREAT`, or `QUICK RESOLVE` (`>= 2:1` crew superiority) to capture prize ships intact.

## Features

- **Dual Rulesets:**
  - **Admiral 16-Bit (Default):** Touch-vector wind arc, AI Wingman Helmsman toggle, auto-pause on fleet contact, clear Repair/Supply badges, optional Coastal Harbor Batteries expansion, and Custom Sea Generator.
  - **Classic 1987:** Strict Merchant-convoy logistics, realistic wind & full "in irons" physics, Fog of War enabled, zero coastal shore batteries, and manual lead broadside bonus.
- **6 Distinct AI Admirals (Ordered Easiest to Hardest):** Thor Foote, Duke of Medina Sidonia, Blackbeard, Maarten Tromp, John Paul Jones, and Lord Admiral Horatio Nelson.
- **10 Handcrafted Campaigns + Seeded Custom Sea Generator:** From *Cadet Trials* and *Caribbean Raiders* to *Trafalgar* and *North Sea Chase*, plus deterministic BFS-verified custom theaters.
- **Original 16-Bit Art & Synthesized Audio:** 6 widescreen backdrops, 44 alpha-cut sprites, 5 FM/chiptune shanty and combat music tracks (`-6.0 dB`), 26 cooldown-throttled SFX (`-0.7 dB`), and 2 ocean/wind loops (`-5.0 / -4.5 dB`).
- **Offline-First & Accessible:** Zero `INTERNET` permission, zero ads/telemetry, Option A dark-first HUD (`>= 48 u` touch targets, WCAG contrast verified), and *Ye Olde Options Shoppe* settings with Reduced Motion support.

## Screenshots (`Pixel_10`, `emu64a16k`)

| Title & Ruleset Select | Campaign Select (Admirals 1-6) | Strategic Nautical Chart |
|---|---|---|
| ![Title](screenshots/01_title.png) | ![Campaigns](screenshots/02_campaign_select.png) | ![Strategic Chart](screenshots/03_strategic_chart.png) |

| Top-Down Broadside Battle | Cutaway Deck Boarding | Custom Sea Generator |
|---|---|---|
| ![Tactical Sea](screenshots/04_tactical_broadside.png) | ![Deck Boarding](screenshots/05_deck_boarding.png) | ![Custom Sea](screenshots/06_custom_sea.png) |

| Ye Olde Options Shoppe | Fleet Pause Modal | About Screen |
|---|---|---|
| ![Options Shoppe](screenshots/07_options_shoppe.png) | ![Pause Modal](screenshots/08_pause_modal.png) | ![About](screenshots/09_about.png) |

## Architecture

```text
app/src/main/java/com/happypuppy/windandbroadside/
├── AndroidLauncher.kt                 # Android 12+ splash hold, edge-to-edge bars, Reduced Motion
├── WindBroadsideGdxGame.kt            # Thin ApplicationAdapter, ExtendViewport(960, 540)
├── sim/                               # 100% Pure Kotlin (zero android.* / com.badlogic.gdx.*)
│   ├── NavalModels.kt
│   ├── WindAndSailingPhysics.kt
│   ├── StrategicSeaSystem.kt
│   ├── TacticalBroadsideSystem.kt
│   ├── DeckBoardingSystem.kt
│   ├── AdmiralAiSystem.kt
│   ├── SeaCampaignCatalog.kt
│   ├── NavalEngine.kt
│   └── NavalSaveCodec.kt
├── render/                            # Cover backdrops, GL_BLEND-safe shapes, zero-GC passes
├── input/                             # Multi-touch chart/helm/boarding + hardware keyboard
├── audio/                             # Cooldown SFX, music switcher, clean loop teardown
├── ui/                                # Option A HUD, StartupSplashController, Options Shoppe
└── data/                              # Local Preferences save persistence
```

## Build, Test & 16 KB Verification

```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
  ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleRelease
```

Verify 16 KB ELF alignment on native libraries in `app-release.apk` (`align 2**14` or `2**16`) and smoke-test on `Pixel_10` (`-s emulator-5564`):

```bash
adb -s emulator-5564 install -r app/build/outputs/apk/release/app-release.apk
adb -s emulator-5564 shell am start -W -n com.happypuppy.windandbroadside/.AndroidLauncher
```

## License

Licensed under the [MIT](LICENSE) License (`Copyright (c) 2026 guyguy2`).
