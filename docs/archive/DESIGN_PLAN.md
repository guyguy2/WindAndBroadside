# Wind & Broadside - 16-Bit The Ancient Art of War at Sea Spiritual Successor Design & Implementation Plan

## 1. Research Summary & Mobile Adaptation (*The Ancient Art of War at Sea*, 1987)

### 1.1 Historical Overview & Evolution
*The Ancient Art of War at Sea* was released in 1987 for MS-DOS and Apple II, followed by Macintosh and PC-98 ports in 1988. Designed and programmed by brothers **Dave Murry** and **Barry Murry** of **Evryware** and published by **Broderbund Software**, it evolved the dual-layer real-time strategy DNA of *The Ancient Art of War* (1984) into Age of Sail naval warfare (16th to early 19th century):
- **Squads -> Naval Squadrons:** Up to **3 ships** attached per squadron, organized into **Frigates**, **Ships of the Line**, and **Flagships**.
- **Terrain & Forts -> Wind, Draft & Ports:** Static land modifiers gave way to continuous wind vectors, momentum, tacking, "in irons" stalls, shallow/shoal hull-draft damage, **Repair Ports**, **Supply Ports**, and **White/Black Crowns**.
- **2-Layer -> 3-Scale Combat:** Strategic Nautical Map -> Top-Down Tactical Sailing & Broadside Gunnery -> Side-View Cutaway **Deck Boarding Action** to capture vessels intact.

### 1.2 Strategic Layer Mechanics (1987 Original)
- **Theater Geography & Draft Hazards:** Scrollable nautical charts with deep ocean, coastlines, islands, straits, shallow/shoal waters, coral reefs, and rough/dangerous waters. Shallow/dangerous water damages ships proportionally to hull draft: heavy **Ships of the Line** and **Flagships** take far worse shoal damage than agile **Frigates**.
- **Coastal Installations & Clarification:**
  - **Repair Ports:** Restores hull and sail condition for anchored squadrons.
  - **Supply Ports:** Replenishes ammunition and provisions.
  - **Crowns (White = Player, Black = Enemy):** Dual-purpose strategic headquarters capable of both repairing and supplying stationed fleets; capturing the enemy's defended Crown wins the campaign.
  - **Factual Distinction on Coastal Forts:** Unlike the 1984 land game and 1992 aerial sequel, the 1987 *The Ancient Art of War at Sea* did **not** include shore-battery fort bombardment sieges (Repair Ports simply resembled forts visually). In **Wind & Broadside**, `CLASSIC 1987` preserves pure port/crown rules while `ADMIRAL 16-BIT` adds optional **Harbor Batteries** as an explicit spiritual-successor expansion.
- **3 Combat Ship Classes + AI Merchant Ships (Max 3 Ships / Squadron):**
  1. **Frigate:** Fastest, lightest warship with minimal shallow-water draft penalties. Essential for Fog of War reconnaissance (replacing 1984's Spies), screening, and raiding enemy merchants.
  2. **Ship of the Line:** Heavy main battle warship with high hull durability, heavy multi-deck broadsides, and large crew capacity; slower and vulnerable in shoals.
  3. **Flagship:** Heavily armed command vessel acting as a mobile strategic objective. Losing all friendly Flagships loses Flagship-objective campaigns.
  4. **AI Merchant Ships (Non-Combat Logistics):** Bright white vessels spawning from map edges and sailing toward ports at **75% the speed of an undamaged Frigate** (`0.75x`). Unless supplies are set to Unlimited, Repair and Supply Ports depend on surviving Merchant arrivals, making commerce raiding and convoy escort central strategic pillars.
- **Zero Ship Production:** You **cannot build new ships** during a campaign. Every lost hull is permanent; growing a fleet requires capturing enemy warships via **boarding**.
- **Wind, Weather & *Ye Olde Options Shoppe*:** Toggleable realistic wind (indicated by Wind Cherubs on the map), Fog of War, unlimited vs merchant-driven supplies, and manual vs auto cannons. Built-in 11 campaigns (*The Spanish Armada*, *Trafalgar*, *Quiberon Bay*, *The Caribbean*, *Straits of Juan de Fuca*, *Old Finly*, and the whimsical alternate-history sailing-ship *Bismarck: N Sea Chase*) plus the **Game Generator** editor.

### 1.3 Tactical Sailing, Broadsides, Boarding & Historical Admirals
- **Top-Down Tactical Sailing & Wind Physics:** Ships cannot sail directly into the wind (no-sail zone); pointing into the wind puts a vessel **"in irons"**, stalling speed until turned off the wind or blown clear. Holding the **weather gauge** (upwind) and **tacking** cleanly govern engagement range, turning inertia, and downwind drift.
- **Broadside Gunnery & Subsystems:** Positioning for full broadsides and crossing the enemy's "T" drives naval gunnery. Players could toggle Auto Cannons or **Manual Aim** (estimating range/elevation relative to the zoom frame for higher accuracy), damaging **Hull** (sinking), **Sails/Rigging** (crippling speed), and **Crew/Morale** (softening defenses before boarding).
- **Cutaway Deck Boarding Combat:** Maneuvering alongside an enemy ship and grappling transitioned to a **side-view cutaway deck display** (Railing, Main Deck, Quarterdeck, Poop Deck, Rigging). Players commanded **Sailors** (cutlass melee) and **Marines** (musket ranged fire) using **Attack, Defend, Move, Retreat** orders to break enemy crew resistance and capture the vessel.
- **Verified Roster of 6 AI Admirals (Ordered Easiest to Hardest):**
  1. **Thor Foote (Fictional / Easiest):** Erratic wildcard who charges recklessly and shifts unexpectedly between headlong attacks and sudden retreats, ignoring wind discipline.
  2. **Duke of Medina Sidonia (Spanish Armada):** Methodical, cautious, defensive; keeps heavy formations tightly grouped around massed broadsides.
  3. **Blackbeard (English Pirate):** Disruptive, unpredictable raider targeting merchant supply lanes and closing aggressively for boarding duels.
  4. **Maarten Tromp (Dutch Admiral):** Disciplined artillery and line-of-battle tactician who exploits wind angles and coordinated broadsides.
  5. **John Paul Jones (Continental Navy):** Daring, relentless close-quarters aggressor pressing for point-blank broadsides and boarding captures.
  6. **Lord Admiral Horatio Nelson (Royal Navy / Hardest):** Premier tactician exploiting the weather gauge, breaking enemy battle lines, and coordinating fleet gunnery ruthlessly.

### 1.4 Mobile Touch UX Challenges & Concrete Solutions

| Mobile UX Friction Point | Root Cause in 1987 Original | Wind & Broadside Mobile Solution |
|---|---|---|
| **Fragmented Multi-Screen UI** | Reviewers (*Compute!*, *BYTE*) noted excessive screen flipping through parchment menus and *Ye Olde Options Shoppe*. | Quick-start presets (**`ADMIRAL 16-BIT`** / **`CLASSIC 1987`**) plus a unified Option A slide-over drawer for *Ye Olde Options Shoppe* toggles. |
| **Multi-Ship Fleet Micromanagement** | Large battles bogged down in keystrokes across every ship, tempting solo-ship cheese. | One-tap Squadron Orders (**`LINE AHEAD`**, **`LINE ABREAST`**, **`INTERCEPT`**, **`ESCORT`**) plus an optional **AI Wingman Helmsman** while you directly steer the lead ship. |
| **Rigid Keyboard Sailing & "In Irons"** | Tapping turning keys and guessing wind angles caused accidental "in irons" stalls. | **Touch-Vector Steering Arc** dragged from your ship with live color coding (**Green** optimal reach, **Amber** close-hauled, **Red** In-Irons stall zone) + 3-step `FURL / BATTLE / FULL` sail buttons (`>= 48 u`). |
| **Fiddly Manual Cannon Aiming** | Estimating drop-off relative to a cursor box was unforgiving in real time. | Port/Starboard **Broadside Firing Cones** with live reload/range pips, one-tap Shot Selector (**`ROUND`**, **`CHAIN`**, **`GRAPE`**), and Auto-Fire vs Manual Lead timing bonus. |
| **Opaque Port Icons & Wind Drift** | Visually ambiguous Repair vs Supply ports and subtle wind cherubs forced manual lookups. | Crisp **Anchor/Hammer** Repair Port vs **Crate/Barrel** Supply Port icons, animated wind-streak ribbons across the sea, and diegetic hull/sail/crew pips. |
| **Clunky Cutaway Boarding Micro** | Keyboard/cursor deck-zone selection felt slow mid-combat. | Streamlined side-view deck with large `>= 48 u` tap zones (**`MAIN`**, **`QUARTER`**, **`POOP`**, **`RIGGING`**), Sailor/Marine stance buttons, and **`QUICK RESOLVE`** when crew superiority `>= 2:1`. |

---

## 2. Project Identity, Recommended Decisions & Toolchain

### 2.1 Explicit Resolutions to Ticket #75 Open Questions
1. **Kanban Board, Project & Column:** Filed on the default **`android`** Kanban board (`board_id=1`) in the **`backlog`** column, targeting standalone project directory `/Users/guy/dev/android/games/wind-and-broadside/`.
2. **Codebase Architecture:** Planned as a **separate standalone repository** (`/Users/guy/dev/android/games/wind-and-broadside/`, `com.happypuppy.windandbroadside`), clean from the land companion game so both have independent package IDs, keystores, store assets, and pure-Kotlin simulation engines.
3. **Implementation Scope:** Full Google Play-ready 16-bit libGDX spiritual successor featuring a complete 10-campaign naval theater arc, all 6 distinct AI Admirals, seed-based Custom Sea Generator, dual rulesets (`ADMIRAL 16-BIT` & `CLASSIC 1987`), custom 16-bit sprites/backdrops, synthesized shanty/combat music + SFX + ambient wind/wave loops, Option A dark-first HUD, and full `Pixel_10` verification.
4. **Research Persistence:** Complete research and design specification saved here in `/Users/guy/dev/android/games/wind-and-broadside/DESIGN_PLAN.md` and referenced directly by the implementation ticket.

### 2.2 Identity, Dual Rulesets & Toolchain Contract
- **Title:** Wind & Broadside
- **Repository Directory:** `/Users/guy/dev/android/games/wind-and-broadside/`
- **Package ID:** `com.happypuppy.windandbroadside` (`cicd/apps.json` alias: `windandbroadside`)
- **Engine & Language:** libGDX `1.14.2` (Kotlin, JVM `17` target)
- **Dual Rulesets (`ADMIRAL 16-BIT` Default vs `CLASSIC 1987`):**
  - **`ADMIRAL 16-BIT` (Default):** Touch-vector wind efficiency arc, AI Wingman Helmsman toggle, auto-pause on fleet contact & boarding, clear Repair/Supply port badges, optional Coastal Harbor Batteries expansion, Custom Sea Generator.
  - **`CLASSIC 1987`:** Strict Merchant-convoy economy, realistic wind + full "in irons" stall physics, Fog of War enabled, zero coastal shore batteries, manual cannon accuracy bonus, 3-ship squadron limit.
- **Viewport & Layout (`sensorLandscape`):** `ExtendViewport(960f, 540f)` Y-up with cover-aspect backdrops:
  - `y = 488..540` (`52 u`): Option A Top HUD Bar (Fleet Roster chips, Wind Cherub Gauge, Speed/Pause controls, Pause button, inset clear of cutouts).
  - `y = 76..488`: Strategic Nautical Chart OR Top-Down Tactical Sea Arena OR Side-View Cutaway Boarding Deck.
  - `y = 0..76`: Contextual Bottom Helm & Gunnery Rail (`FURL/BATTLE/FULL`, `ROUND/CHAIN/GRAPE`, `FIRE PORT/STBD`, `GRAPPLE/BOARD`, or Boarding Sailor/Marine stances).
- **Build & Google Play Compliance:**
  - Gradle `9.9.2`, AGP `9.5.2` (built-in Kotlin; do not apply `org.jetbrains.kotlin.android`), Gradle daemon pinned to JDK 21 via `gradle/gradle-daemon-jvm.properties`.
  - `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36` (enforced via `androidComponents` release variant gate).
  - `abiFilters += listOf("arm64-v8a", "x86_64")`.
  - Extract `natives-arm64-v8a` and `natives-x86_64` `.so` files into git-ignored `app/src/main/jniLibs/` via `:app:copyAndroidNatives`, with `packaging.jniLibs.useLegacyPackaging = false` for 16 KB ELF alignment.
  - Release build: `isMinifyEnabled = true`, `isShrinkResources = true`, `app/proguard-rules.pro` keeping `com.badlogic.gdx.**` and native methods, `ndk.debugSymbolLevel = "SYMBOL_TABLE"`.
  - Zero `INTERNET` permission in `AndroidManifest.xml` (100% offline-first, no ads, no telemetry).
  - Dependencies: `androidx.core:core-splashscreen:1.2.0`, `com.badlogicgames.gdx:gdx:1.14.2`, `com.badlogicgames.gdx:gdx-backend-android:1.14.2`, `junit:junit:4.13.2`.
  - Workspace compliance: MIT `LICENSE` (`Copyright (c) 2026 guyguy2`), `AGENTS.md` + `CLAUDE.md -> AGENTS.md` symlink, and shared skills synced via `bash /Users/guy/dev/android/android-hub/scripts/sync-skills.sh --repo /Users/guy/dev/android/games/wind-and-broadside`.
- **Canonical Emulator:** `Pixel_10` on `emulator-5564` (always pass `-s emulator-5564`, use `-read-only` for parallel instances, never use bare `adb`, never install test builds on physical phones).

---

## 3. Pure-Kotlin Simulation Architecture (`sim/`)

All wind vectors, polar sailing speeds, shallow-water draft damage, merchant-fed port logistics, broadside arcs, subsystem damage, cutaway deck boarding, AI Admirals, campaigns, and save serialization live in 100% pure Kotlin under `app/src/main/java/com/happypuppy/windandbroadside/sim/` with zero `android.*` or `com.badlogic.gdx.*` imports so `./gradlew :app:testDebugUnitTest` executes deterministically on the JVM in under a second.

### 3.1 Fixed-Timestep Loop & Wind/Sailing Physics (`WindAndSailingPhysics.kt`)
- **Fixed Step:** `STEP = 1f / 60f` (`60 Hz`), `dt` clamped at `<= 0.05f`, max `4` substeps per frame; time scales `0f` (Paused), `0.5f`, `1.0f`, `2.0f`, `4.0f` (chart fast-forward).
- **Deterministic PRNG:** Pure-Kotlin `SplitMix64` for wind shifts, cannon dispersion, boarding skirmishes, and Custom Sea Generator maps.
- **Polar Sailing Curve & "In Irons" Physics:**
  - Angle off the wind `theta` (`0 deg` = dead into wind, `180 deg` = dead downwind):
    - `theta < 32 deg`: **IN IRONS** no-sail zone (`thrust = 0f`, velocity decays via drag and ship drifts slowly downwind until rudder turns bow past `32 deg`).
    - `32..65 deg`: Close-Hauled (`0.55x..0.78x` base class speed).
    - `65..135 deg`: Beam/Broad Reach (`1.00x` optimal speed, **Green** steering arc).
    - `135..180 deg`: Running Downwind (`0.82x` speed).
  - **Sail Trim States:** `FURL` (`0%` thrust, tightest turning radius), `BATTLE` (`70%` speed, responsive maneuvering, reduced rigging hitbox), `FULL` (`100%` speed, gradual acceleration/deceleration inertia).
  - **Shallow-Water Draft Penalty:** Crossing `SHOAL` / `REEF` applies draft-scaled hull damage (`Frigate = 0.35x`, `Ship of the Line = 1.00x`, `Flagship = 1.25x`) and halts momentum on reefs.

### 3.2 Strategic Sea Economy, Squadrons & Merchant Convoys (`StrategicSeaSystem.kt`)
- **3 Ship Classes (`ShipClass`):**
  - `FRIGATE`: Max speed `100 u/s`, Hull `100`, Sails `90`, Crew `65`, Broadside Guns `16`, Sight Radius `6` tiles (best scout).
  - `SHIP_OF_THE_LINE`: Max speed `68 u/s`, Hull `220`, Sails `130`, Crew `135`, Broadside Guns `36`, Sight Radius `4` tiles.
  - `FLAGSHIP`: Max speed `60 u/s`, Hull `280`, Sails `150`, Crew `170`, Broadside Guns `44`, Sight Radius `5` tiles (Flagship-objective anchor).
- **Squadrons (`<= 3` Ships):** Attach/Detach adjacent friendly vessels up to `3` ships per squadron. Speed matches the slowest non-crippled vessel in the squadron.
- **Merchant Convoy Economy:**
  - `MERCHANT_SHIP` spawns at friendly/enemy ocean edge lanes at `75%` undamaged Frigate speed (`75 u/s`) heading to nearest Supply or Repair Port.
  - Each arriving Merchant adds `+50` Supply or Repair stock to its destination port (ignored when `SupplyMode == UNLIMITED`). Intercepting and sinking/capturing enemy Merchants starves hostile ports of ammunition and repair timber!
  - **Crowns (`WHITE_CROWN`, `BLACK_CROWN`):** Function as combined Repair + Supply harbors and strategic capture targets.

### 3.3 Broadsides, Subsystems & Cutaway Deck Boarding (`TacticalBroadsideSystem.kt`, `DeckBoardingSystem.kt`)
- **3 Shot Types (`ShotType`):**
  - `ROUND_SHOT`: `1.00x` Hull damage, `0.30x` Sail, `0.25x` Crew (sinks ships).
  - `CHAIN_SHOT`: `0.25x` Hull, `1.50x` Sail/Rigging damage (cripples speed and traps enemy ships for boarding).
  - `GRAPE_SHOT`: `0.15x` Hull, `0.25x` Sail, `1.65x` Crew damage at close range (softens crew prior to grappling without sinking the prize).
- **Crossing the T & Manual Lead Bonus:** Bow/stern raking shots deal `1.45x` structural + crew shock; manual aim firing inside the optimal broadside cone grants `+20%` precision over auto-fire.
- **Cutaway Deck Boarding (`DeckBoardingSystem.kt`):**
  - Triggered when relative speed `< 28 u/s` and hull-to-hull distance `<= 42 u` with **Grapple / Board** order.
  - 5 connected deck zones: `RAILING` <-> `MAIN_DECK` <-> `QUARTERDECK` <-> `POOP_DECK` plus elevated `RIGGING`.
  - Squads split into **Sailors** (cutlass melee, `1.4x` charge power) and **Marines** (muskets, ranged cross-deck fire from Quarterdeck/Rigging).
  - Victory captures the ship intact with remaining crew split as prize crew (or transfers captured Flagship/Crown control).

### 3.4 Six Historical AI Admirals (`AdmiralAiSystem.kt`) & 10 Campaigns (`SeaCampaignCatalog.kt`)
All 6 verified opponents implement distinct strategic and tactical sailing profiles:
1. **Thor Foote (`THOR_FOOTE`, Easiest):** Erratic charge/retreat cycles, ignores weather gauge and shoal caution.
2. **Duke of Medina Sidonia (`MEDINA_SIDONIA`):** Defensive, keeps heavy Ships of the Line in tight line-ahead formation protecting Crowns and convoys.
3. **Blackbeard (`BLACKBEARD`):** Aggressive Frigate merchant raider; closes quickly using Chain/Grape shot to force boarding duels.
4. **Maarten Tromp (`MAARTEN_TROMP`):** Disciplined tacker; fights relentlessly for the upwind weather gauge and coordinated broadsides.
5. **John Paul Jones (`JOHN_PAUL_JONES`):** Relentless close-quarters duelist; prioritizes capturing larger ships through aggressive grappling.
6. **Lord Admiral Horatio Nelson (`HORATIO_NELSON`, Hardest):** Master fleet tactician; splits/merges squadrons dynamically, breaks enemy lines across the wind, and times raking broadsides.

| # | Campaign | Admiral | Sea Theater | Rules & Hazards | Core Naval Objective & Lesson |
|---|---|---|---|---|---|
| **1** | **Cadet Trials** | Thor Foote | Azure Archipelago | Calm Wind, Open Sea | Sailing polar curve, avoiding "in irons", first broadside capture |
| **2** | **Caribbean Raiders** | Blackbeard | Turquoise Reefs | Shoals, Islands, Fog | Frigate commerce raiding (`0.75x` Merchants) & guarding Supply Ports |
| **3** | **Spanish Armada** | Medina Sidonia | English Channel | Shifting Wind, Shoals | Breaking heavy Ship-of-the-Line formations using weather gauge |
| **4** | **Quiberon Bay** | Maarten Tromp | Rocky Bay | Heavy Reefs, Strong Wind | Draft management (Frigates in shoals vs Ships of the Line) |
| **5** | **Straits of Mist** | Blackbeard | Narrow Strait | Dense Fog, Islands | Frigate reconnaissance screen & Chain-Shot boarding ambush |
| **6** | **Commerce Blockade** | Medina Sidonia | Twin Harbor Sea | Merchant Economy ON | Starving enemy Repair/Supply ports by cutting convoy lanes |
| **7** | **Trafalgar** | Horatio Nelson | Cape Sunset Sea | Realistic Wind, 2x3 Fleet | Line-breaking, crossing the T, and fleet Flagship duel |
| **8** | **Crown Island Siege** | John Paul Jones | Fortified Atoll | Optional Harbor Forts | Capturing the enemy Black Crown through coordinated fleet assault |
| **9** | **Hurricane Passage** | Maarten Tromp | Stormy Deep | Shifting Gales, Rough Sea | Surviving rough-water attrition and tacking in shifting gales |
| **10** | **North Sea Chase** | Horatio Nelson | Northern Sea | Whimsical Super-Galleon | Hunting an outsized Flagship dreadnought before it reaches port |

Plus **Custom Sea Generator:** Deterministic seed + coastline/island density, wind variability, Admiral (`1..6`), Supply mode, Fog of War, and Coastal Batteries toggle.

### 3.5 Canonical 3-Scale `GamePhase` State Machine & Persistence (`NavalSaveCodec.kt`)
```text
INTRO ---> READY ---> CAMPAIGN_SELECT ---> STRATEGIC_CHART <---> TACTICAL_SEA <---> DECK_BOARDING
                                                 |                    |                    |
                                                 v                    v                    v
                                              PAUSED               PAUSED          VICTORY / DEFEAT
```
- `onPause()` and Android `BACK` transition active play to `PAUSED`, halting looping ocean/wind loops cleanly and saving atomic state.
- `NavalSaveCodec` persists unlocked campaigns (`1..10`), star ratings, captured ships tally, *Ye Olde Options Shoppe* settings, and safe fallbacks on corrupt strings.

---

## 4. 16-Bit Art Direction, Original Asset Manifest & Synthesized Audio Pipeline

Follow `/Users/guy/dev/android/games/common_ui/ASSET_PIPELINE.md` strictly so every visual and audio asset is 100% original, cohesive, license-safe, and verified before integration.

### 4.1 Visual Asset Direction & Processing (`scripts/process_sprites.py`)
- **Unified Style Prefix (`image-generator` subagents):**
  > `1990s 16-bit SNES Amiga Age of Sail maritime pixel art, crisp dark outlines, sunlit ocean blues and weathered oak timber colors, strictly NO text, NO letters, NO numbers, NO watermarks, NO UI chrome.`
- **Chroma-Key Rules:** Generate `1:1` sprites on flat solid `#FF00FF` magenta with generous margins, zero floor shadow, and **strictly NO pink or magenta on sails, flags, coats, or wood** (use navy/ivory/gold for Player and charcoal/crimson for Enemy).
- **Post-Processing & QA:** `scripts/process_sprites.py` runs via `uv run --no-project --with pillow --with numpy` (corner BFS alpha-cut, enclosed interior cutout pass for rigging gaps/wheel spokes/port arches, 2px despill, tight-crop/resize, and dark checkerboard contact-sheet QA).

### 4.2 Complete Original Visual Asset Manifest (`app/src/main/assets/`)
- **6 Widescreen 16-Bit Backdrops (`sprites/bg_*.png`, `1024 x 576`, `0.72x` brightness + vignette, cover-aspect scaled):**
  1. `bg_sea_azure.png` (deep sapphire open sea with subtle waves, clear center for tactical sailing)
  2. `bg_sea_storm.png` (slate-teal stormy swells and distant squall clouds)
  3. `bg_sea_trafalgar_sunset.png` (warm amber-dusk ocean horizon)
  4. `bg_sea_caribbean_reef.png` (clear turquoise shallow-water sandbar backdrop)
  5. `bg_sea_fog_strait.png` (misty slate-blue strait waters)
  6. `bg_boarding_cutaway_deck.png` (side-view wooden galleon cutaway showing Railing, Main Deck, Quarterdeck, Poop Deck, and Rigging)
- **44 Alpha-Cut 16-Bit Sprites (`sprites/`):**
  - **Strategic Chart Icons & Ports (10):** `port_repair_blue.png`, `port_repair_red.png`, `port_supply_blue.png`, `port_supply_red.png`, `crown_white.png`, `crown_black.png`, `coastal_battery.png`, `island_rock.png`, `reef_shoal.png`, `wind_cherub_compass.png` (`52px` h)
  - **Top-Down Warships & Merchant (14):** `ship_frigate_blue.png`, `ship_frigate_blue_damaged.png`, `ship_frigate_red.png`, `ship_frigate_red_damaged.png`, `ship_line_blue.png`, `ship_line_blue_damaged.png`, `ship_line_red.png`, `ship_line_red_damaged.png`, `ship_flagship_blue.png`, `ship_flagship_blue_damaged.png`, `ship_flagship_red.png`, `ship_flagship_red_damaged.png`, `ship_merchant_white.png`, `ship_wake_foam.png` (`64px..88px` h)
  - **Cutaway Boarding Crew (8):** `sailor_blue_cutlass.png`, `sailor_blue_slash.png`, `sailor_red_cutlass.png`, `sailor_red_slash.png`, `marine_blue_musket.png`, `marine_blue_fire.png`, `marine_red_musket.png`, `marine_red_fire.png` (`54px` h)
  - **Naval FX & Projectiles (6):** `fx_cannonball.png`, `fx_chain_shot.png`, `fx_grape_scatter.png`, `fx_water_plume.png`, `fx_cannon_smoke.png`, `fx_grapple_hook.png` (`24px..40px` h)
  - **6 Admiral Portraits (6):** `admiral_thor_foote.png`, `admiral_medina.png`, `admiral_blackbeard.png`, `admiral_tromp.png`, `admiral_jpjones.png`, `admiral_nelson.png` (`72px` h)
- **Branding, Fonts & System Splash:**
  - `fonts/arcade_ui.fnt` + `fonts/arcade_ui.png` (tabular monospace digits + crisp HUD/modal glyph set)
  - `images/happy_puppy_logo.png` (copied from `/Users/guy/dev/android/common/puppy_logo_w_word.png`)
  - `res/drawable-xxxhdpi/splash_branding_happy_puppy.webp` (`800x320`) + `values/styles.xml` `#0B1020` Android 12+ system splash + adaptive vector anchor-and-cannon launcher icon (`res/mipmap-anydpi-v26/`).

### 4.3 Original Synthesized 16-Bit Music, SFX & Sea Loops (`scripts/generate_audio.py`)
Synthesize all audio as original `22050 Hz` 16-bit mono PCM `.wav` files, verified via `ffmpeg -af volumedetect`:
- **5 Original 16-Bit Music Tracks (`-6.0 dB` peak, FM accordion/concertina, fife, snare, brass & plucked strings):**
  1. `music/title_hornpipe_shanty.wav` - Spirited 16-bit nautical hornpipe title theme
  2. `music/strategic_voyage.wav` - Steady sea-chart adventure theme
  3. `music/broadside_thunder.wav` - Tense rhythmic naval battle theme
  4. `music/boarding_cutlass_clash.wav` - Fast-paced swashbuckling boarding duel track
  5. `music/victory_salvo_fanfare.wav` - Celebratory maritime brass salvo fanfare
- **26 Original 16-Bit Sound Effects (`-0.7 dB` peak, cooldown-throttled `>= 45 ms`) + 2 Ambient Loops:**
  - *Ambient Loops (2):* `sfx/loop_ocean_waves.wav` (`-5.0 dB` peak), `sfx/loop_wind_gust.wav` (`-4.5 dB` peak)
  - *Naval Gunnery & Damage (9):* `broadside_salvo.wav`, `cannon_pop_single.wav`, `chain_shot_whirr.wav`, `grape_shot_blast.wav`, `hull_timber_splinter.wav`, `sail_rigging_tear.wav`, `water_splash_plume.wav`, `ship_sink_groan.wav`, `coastal_battery_boom.wav`
  - *Sailing & Strategic Chart (9):* `sail_unfurl_snap.wav`, `rigging_creak.wav`, `in_irons_flap.wav`, `bosun_whistle.wav`, `wind_shift_whoosh.wav`, `reef_scrape_crunch.wav`, `repair_hammer_clink.wav`, `merchant_supply_chime.wav`, `crown_captured_bell.wav`
  - *Boarding & UI (8):* `grapple_hook_clank.wav`, `cutlass_clash.wav`, `musket_volley_crack.wav`, `ship_captured_cheer.wav`, `encounter_horn.wav`, `pause_toggle.wav`, `ui_compass_tap.wav`, `defeat_bell.wav`

---

## 5. Mobile Touch Controls, Option A Dark-First UI & Accessibility

### 5.1 Three-Scale Touch Controls (`NavalInputController.kt`)
- **Strategic Nautical Chart (all controls `>= 48 u`, `>= 8 u` gaps):**
  - Tap squadron to select and highlight shallow-water draft warnings along dragged course waypoints.
  - Drag squadron onto adjacent friendly squadron to Attach (`<= 3` ships); tap `DETACH` in bottom rail to split off fast Frigate scouts.
  - Top-right speed bar (`PAUSE`, `0.5x`, `1x`, `2x`, `4x`); top-center **Wind Cherub Compass**.
- **Top-Down Tactical Sea Arena:**
  - **Touch-Vector Helm Arc:** Drag from selected lead ship to set target heading; arc renders **Green** (Optimal Reach), **Amber** (Close-Hauled), or **Red** (In-Irons No-Sail Zone) directly around the bow.
  - **Left Rail (`>= 48 u`):** Sail Trim buttons (`FURL`, `BATTLE`, `FULL`) + Squadron Orders (`LINE AHEAD`, `LINE ABREAST`, `ESCORT`, `AI HELM`).
  - **Right Rail (`>= 48 u`):** Shot Selector (`ROUND`, `CHAIN`, `GRAPE`), `FIRE PORT` / `FIRE STBD` (plus Auto-Fire toggle), and contextual **`GRAPPLE / BOARD`** button lighting up whenever within boarding range & speed.
- **Side-View Cutaway Boarding Deck:**
  - Tap deck zones (`RAILING`, `MAIN`, `QUARTER`, `POOP`, `RIGGING`) + large `>= 48 u` Sailor/Marine stance buttons (`CHARGE`, `HOLD`, `VOLLEY`, `RETREAT`) + `QUICK RESOLVE` when friendly crew outnumbers defenders `>= 2:1`.
- **Hardware Keyboard Bindings:** `Left/Right/A/D` steer rudder, `W/S` step sails, `Q/E` fire Port/Starboard, `1/2/3` select Round/Chain/Grape shot, `B` Grapple/Board, `Space`/`P` Pause.

### 5.2 Option A Dark-First HUD & *Ye Olde Options Shoppe* (`NavalHudAndModals.kt`)
Follow `/Users/guy/dev/android/games/common_ui/STANDARDS.md`:
- **Shared Palette Tokens:** `bg_canvas = #0B1020`, `surface_hud = #11182C` (95% alpha), `surface_card_elevated = #18223D`, `border_subtle = #2B3A5C`, `scrim_modal = #070B16` (72% alpha), `text_primary = #F8FAFC`, `text_secondary = #94A3B8`, `accent_primary = #22D3EE`, `accent_warn = #F59E0B`, `accent_danger = #FB7185`, `accent_success = #34D399`.
- **Automated WCAG Contrast Verification:** `SaveCodecAndContrastTest.kt` asserts `>= 4.5:1` text contrast and `>= 3.0:1` accent contrast.
- **Settings (*Ye Olde Options Shoppe* - Option A Grouped Cards, Every Toggle Wired):**
  1. **Audio & Feedback:** Music (`On/Off`), Sound Effects (`On/Off`), Sea Ambience (`On/Off`), Haptics (`On/Off`).
  2. **Naval Realism & Gameplay:** Ruleset (`Admiral 16-Bit` / `Classic 1987`), Realistic Wind (`On/Off`), Merchant-Fed Supply (`Realistic` / `Unlimited`), Fog of War (`On/Off`), Cannons (`Manual Lead` / `Auto-Fire`), Coastal Batteries (`Off/On`), Auto-Pause on Encounter (`On/Off`).
  3. **Accessibility:** Reduced Motion (`Off/On`, OR'd with system `ANIMATOR_DURATION_SCALE == 0`).
  4. **Data & About:** Reset Campaign Progress (confirmation modal with **`Cancel`** safe default) and **About Wind & Broadside** (`versionName (versionCode)`, Happy Puppy badge, `"Offline-first - No data collected"`, Privacy Policy link, MIT License).
- **Splash & Studio Intro (`StartupSplashController.kt`):** Android 12+ system splash (`#0B1020`, emblem, `splash_branding_happy_puppy.webp`), handing over seamlessly into the `~1.1 s` tap-to-skip Happy Puppy Presents + Wind & Broadside intro.

---

## 6. Kotlin + libGDX Architecture & Exact File Layout

```text
/Users/guy/dev/android/games/wind-and-broadside/
├── AGENTS.md
├── CLAUDE.md -> AGENTS.md
├── LICENSE                                  # MIT License (Copyright (c) 2026 guyguy2)
├── README.md
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── gradle/
│   ├── libs.versions.toml
│   └── gradle-daemon-jvm.properties         # Toolchain pinned to JDK 21
├── screenshots/                             # Verified Pixel_10 emulator captures
├── scripts/
│   ├── process_sprites.py                   # Alpha-cut, interior cutout, 2px despill, contact sheet
│   └── generate_audio.py                    # 5 music tracks + 26 SFX + 2 sea loops WAVs
└── app/
    ├── build.gradle.kts                     # libGDX 1.14.2, targetSdk = 36, copyAndroidNatives, R8
    ├── proguard-rules.pro
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml          # sensorLandscape, exported launcher, zero INTERNET perm
        │   ├── assets/
        │   │   ├── fonts/                   # arcade_ui.fnt + arcade_ui.png
        │   │   ├── images/                  # happy_puppy_logo.png
        │   │   ├── music/                   # 5 synthesized 16-bit WAV tracks (-6.0 dB peak)
        │   │   ├── sfx/                     # 26 SFX (-0.7 dB) + 2 loops (-4.5/-5.0 dB) WAVs
        │   │   └── sprites/                 # 6 backdrops + 44 alpha-cut sprites
        │   ├── res/                         # Adaptive launcher icon + #0B1020 splash theme + strings.xml
        │   └── java/com/happypuppy/windandbroadside/
        │       ├── AndroidLauncher.kt       # Splash hold, edge-to-edge dark bars, ANIMATOR_DURATION_SCALE
        │       ├── WindBroadsideGdxGame.kt  # Thin ApplicationAdapter, ExtendViewport(960, 540), lifecycle
        │       ├── sim/                     # 100% PURE KOTLIN (zero android.* / com.badlogic.gdx.* imports)
        │       │   ├── NavalModels.kt       # ShipClass, ShotType, SailTrim, AdmiralId, GamePhase
        │       │   ├── WindAndSailingPhysics.kt # Polar wind speed, "in irons" stall, inertia, shoal draft
        │       │   ├── StrategicSeaSystem.kt # 3-ship squadrons, Repair/Supply/Crowns, 0.75x Merchants, Fog
        │       │   ├── TacticalBroadsideSystem.kt # Broadside cones, crossing T, Hull/Sail/Crew damage
        │       │   ├── DeckBoardingSystem.kt # 5 cutaway deck zones, Sailors vs Marines, prize capture
        │       │   ├── AdmiralAiSystem.kt   # All 6 historical/fictional Admirals & tactical personalities
        │       │   ├── SeaCampaignCatalog.kt # 10 naval campaigns + seeded Custom Sea Generator
        │       │   ├── NavalEngine.kt       # 60 Hz fixed-step accumulator, 3-scale transitions, victory
        │       │   └── NavalSaveCodec.kt    # Corruption-safe progress, fleet records & Shoppe settings
        │       ├── render/
        │       │   ├── NavalSprites.kt      # Texture loader & centralized dispose()
        │       │   ├── StrategicChartRenderer.kt # Parchment/sea chart, wind ribbons, ports, draft warnings
        │       │   └── TacticalAndBoardingRenderer.kt # Top-down ships/wakes + cutaway boarding deck, GL_BLEND
        │       ├── input/
        │       │   └── NavalInputController.kt # Touch-vector helm arc, sail/shot rails, boarding deck taps
        │       ├── audio/
        │       │   └── NavalAudioController.kt # Cooldown SFX pool, looping sea/wind waves, haptics
        │       ├── ui/
        │       │   ├── GameUiPrimitives.kt  # Option A dark-first HUD bar, modal cards, buttons, hit-testing
        │       │   ├── StartupSplashController.kt # Tap-to-skip Happy Puppy intro controller
        │       │   └── NavalHudAndModals.kt # Wind Cherub HUD, Options Shoppe, Admiral Briefing, About
        │       └── data/
        │           └── GameRepository.kt    # Local Preferences (campaign stars, Options Shoppe settings)
        └── test/java/com/happypuppy/windandbroadside/sim/
            ├── WindAndSailingPhysicsTest.kt # Polar curve, "in irons" stall, tacking, draft shoal damage
            ├── MerchantAndSupplyEconomyTest.kt # 0.75x Merchant speed, port resupply, blockade starvation
            ├── BroadsideAndSubsystemDamageTest.kt # Round/Chain/Grape shot, crossing the T, lead aim
            ├── DeckBoardingAndCaptureTest.kt # Sailors vs Marines, 5 deck zones, ship prize capture
            ├── AdmiralAiAndCampaignFairnessTest.kt # All 6 Admiral traits, 10 campaigns solvability
            └── SaveCodecAndContrastTest.kt  # Save round-trips, corrupt fallbacks, WCAG contrast checks
```

---

## 7. Phased Implementation & Verification Plan

### Phase 1: Repository Scaffold, Pure-Kotlin Simulation & Fairness Proofs
1. Scaffold `/Users/guy/dev/android/games/wind-and-broadside/` (`com.happypuppy.windandbroadside`, Gradle `9.9.2`, AGP `9.5.2`, libGDX `1.14.2`, `targetSdk = 36`, `copyAndroidNatives`, `useLegacyPackaging = false`, R8 + `proguard-rules.pro`, `gradle-daemon-jvm.properties` JDK 21, zero `INTERNET` permission, `AGENTS.md`, `CLAUDE.md -> AGENTS.md`, MIT `LICENSE`, synced shared skills).
2. Implement all `sim/` modules (`NavalModels.kt`, `WindAndSailingPhysics.kt`, `StrategicSeaSystem.kt`, `TacticalBroadsideSystem.kt`, `DeckBoardingSystem.kt`, `AdmiralAiSystem.kt`, `SeaCampaignCatalog.kt`, `NavalEngine.kt`, `NavalSaveCodec.kt`) with zero Android or libGDX imports.
3. Write `>= 55` deterministic JVM unit tests across the 6 test suites verifying wind polar curves, "in irons" stall/recovery, draft-scaled shoal damage, `0.75x` Merchant convoy speed & blockade starvation, Round/Chain/Grape subsystem damage, cutaway deck boarding ship capture, all 6 Admiral AI profiles, all 10 campaign connectivity/solvability proofs, and WCAG contrast.

### Phase 2: Custom 16-Bit Art, Contact-Sheet QA & Synthesized Audio
1. Launch parallel `image-generator` subagents using the unified 16-bit Age of Sail maritime pixel-art style prefix to generate all `6` widescreen backdrops and `44` sprites on flat `#FF00FF` magenta (zero pink/magenta on subjects).
2. Run `scripts/process_sprites.py` via `uv` for BFS alpha-cut, enclosed interior cutout pass, 2px magenta despill, tight-crop/resize, and dark checkerboard contact-sheet QA; visually inspect and regenerate any asset with uncut pockets or fringe halos.
3. Copy `/Users/guy/dev/android/common/puppy_logo_w_word.png` to `assets/images/happy_puppy_logo.png` and wire `arcade_ui.fnt/.png`, `#0B1020` system splash, and adaptive vector anchor-and-cannon launcher icon.
4. Run `scripts/generate_audio.py` to synthesize all `5` original 16-bit music tracks (`-6.0 dB` peak), `26` SFX (`-0.7 dB` peak), and `2` ambient sea/wind loops (`-4.5` / `-5.0 dB` peak), and verify every `.wav` file with `ffmpeg -af volumedetect`.

### Phase 3: Rendering, Three-Scale Touch Controls, Audio & Option A UI
1. Implement `NavalSprites.kt`, `StrategicChartRenderer.kt`, and `TacticalAndBoardingRenderer.kt` (cover-aspect sea/deck backdrops, animated wind ribbons, live steering arcs, broadside cones, cutaway boarding crew combat, `GL_BLEND` hygiene, zero per-frame allocations).
2. Implement `NavalInputController.kt` (chart waypoint drag, attach/detach squadrons, touch-vector helm arc, sail/shot controls, boarding deck zone taps) and `NavalAudioController.kt` (cooldown SFX pool, clean ocean/wind loop teardown on pause, haptics, `reducedMotion`).
3. Implement `GameUiPrimitives.kt`, `StartupSplashController.kt`, `NavalHudAndModals.kt`, `GameRepository.kt`, `WindBroadsideGdxGame.kt`, and `AndroidLauncher.kt`.

### Phase 4: Full Verification Gate, `Pixel_10` Smoke Test & Local Commit
1. Run full Gradle verification:
   ```bash
   JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
     ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleRelease
   ```
2. Verify `16 KB` ELF page alignment (`align 2**14` or `2**16`) on all `lib/arm64-v8a/*.so` and `x86_64` entries inside `app-release.apk` via `llvm-objdump -p`.
3. Install and smoke-test `app-release.apk` on `Pixel_10` (`-s emulator-5564`) exercising Title, Campaign Select, Strategic Nautical Chart & Merchant Raiding, Top-Down Tactical Sailing & Broadsides, Cutaway Deck Boarding Ship Capture, Custom Sea Generator, Pause/Resume + `HOME` auto-pause, *Ye Olde Options Shoppe*, and About with clean `logcat` and verified screenshots in `screenshots/`.
4. Write `README.md` with screenshot gallery, *The Ancient Art of War at Sea* (1987) heritage, architecture tree, and `[MIT](LICENSE)` link, then initialize local git and commit verified changes cleanly on `main` (never push to remote or publish to Google Play without explicit approval).
