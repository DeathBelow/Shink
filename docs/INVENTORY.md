# ShinColle Rewrite — Feature Inventory

Source: ShinColle 1.12.2 by PinkaLulan (MIT). Target: latest Minecraft (26.3.x) + NeoForge.
This is the checklist of what the old mod did. Numbers and balance are **not** carried over.

Legend: `[ ]` not started · `[~]` in progress · `[x]` done · `[cut]` dropped on purpose

## 1. Ship girls (46 classes, 19 also have hostile "Mob" variants)

Done so far: Akatsuki, Hibiki, Ikazuchi, Inazuma, Kongou; abyssal Destroyers I, Ro, Ha, Ni.

**Shipgirls (friendly + hostile variant)**
- Battleships: Kongou, Hiei, Haruna, Kirishima, Nagato, Yamato
- Carriers: Akagi, Kaga
- Heavy cruisers: Atago, Takao
- Light cruisers: Tenryuu, Tatsuta
- Destroyers: Akatsuki, Hibiki, Ikazuchi, Inazuma, Shimakaze
- Submarines: Ro-500, U-511

**Abyssals**
- Destroyers: I, Ro, Ha, Ni-class, Destroyer Hime
- Cruisers: Ri, Ne-class, Heavy Cruiser Hime
- Carriers: Wo-class, Carrier Hime, CV WD
- Battleships: Ru, Ta, Re-class, Battleship Hime
- Submarines: Ka, Yo, So-class, Submarine Hime, SS NH
- Installations / Hime: Airfield, Harbour, Isolated, Midway, Northern
- Transport: Wa-class

## 2. Other entities
- **Mounts** (rideable rigging for Hime): Airfield, Battleship, Carrier, Carrier WD, Harbour, Isolated, Midway, Submarine Hime
- **Summons**: airplanes (generic, Takoyaki, torpedo bomber, Zero — friendly and hostile), Floating Fort, Rensouhou (3 variants)
- **Projectiles**: Abyss missile, beam, static projectile, ship fishing hook
- Custom item entity (`BasicEntityItem`)

## 3. Core ship systems
- [x] Ownership / taming — egg ships hatch empty (no ammo, grudge or morale); a combat ration claims her; Owner Paper transfers
- [ ] Stats: HP, firepower (light/heavy/air), armor, attack speed, move speed, range, crit, double/triple hit, dodge, AA, ASW, regen, knockback resist
- [~] Leveling + XP — XP from kills, cap 150, HP/damage growth done; training book TODO
- [x] Morale / emotion system + emotes (emotion bubbles: heart, sweat, ?, !, ..., anger, note, tears)
- [x] Ammo & grudge (fuel) consumption — every ship carries light ammo and heavy ammo, fuel burn, hand-loading, cargo auto-restock
- [~] Equipment — 6 slots on the ship screen; 29 small-build items (single/twin cannons, AA guns, torpedoes, armor, radar/sonar,
      shells, compass, flare, searchlight) with HP, firepower, defense, fire rate, speed (floored at 50%), range, crit, accuracy,
      evasion, anti-air, anti-sub, knockback, XP. Large-build items, aircraft, turbines, catapults (more planes), Drum Canister
      (crane hauls 4x, double stock), Pumps Station (fluid into buckets / Ship Tanks). TODO: night effects
      of flare/searchlight, ammo/fuel cost of heavy gear, double/triple hits, enchanting
- [~] Ship screen — reworked with tabs (Status / Combat / Behavior) + tooltips: cargo, stats, HP/XP/ammo/fuel bars, Resupply, rename,
      combat on/off, On-sight, Flee HP%, Follow min/max, Pick up items. TODO as systems arrive: equipment slots, kills,
      armor/move stats, marriage, formation, emotion icon, kanji name + class badge, anti-air/anti-sub, timekeeper,
      waypoint stay time, combat rations, held item / appearance toggles, hopper sides, pickup filter
- [ ] Teams + formations with formation buffs (`GuiFormation`)
- [~] Combat AI — light guns (instant hit) + heavy shells (arcing, splash, own reload), each toggleable; aircraft, submarines, guarding, waypoints TODO; friendly-fire / line-of-fire check TODO
- [~] Custom pathfinding — walk on water surface done; air movement TODO
- [x] Marriage ring (needs 100% bond), repair (bucket, Repair Goddess), modernization kit, combat rations / food
- [cut] Chunk loading by ships (ships are remembered with coordinates instead)
- [x] Work areas: Operations Table inside a Frame outline (4×4 to 48×48 inside, pillar sets height); fleet assigned with the scepter;
      jobs Quarry (3-block layers, wall staircase, stops at fluids), Logging, Farming, Fishing, Kitchen, Workshop, Ranching, Port;
      cranes in the outline join with tags (Name Tag) and are controlled from the table; ships unload / resupply / load at them
- [x] Timekeeping voice lines (hourly; one ship, once per hour change, never with time stopped)
- [x] Ship Capsule (store ship as item), spawn eggs, Kaitai Hammer (dismantle)

## 4. Blocks & machines
- [~] Small Shipyard — Ships / Equipment mode buttons (once or repeat), original roll rules; Kongou moves to Large Shipyard later
- [x] Large Shipyard (multiblock: Heavy Grudge on a Polymetal frame) — stock, 100-1000 amounts, ships/equipment
- [x] Crane — unload / load / resupply between a chest and a ship below it
- [x] Admiral's Desk + Guide Book + Radar (guide pages, radar, ship list)
- [x] Waypoint block (linked with the Target Wrench; fleets guarding at one patrol the route)
- [x] Vol Core / Vol Block
- [~] Resource blocks: Abyssium [x], Polymetal [x] (+ ore [x], gravel [x]), Grudge [x] (+ Heavy, Heavy Deco, XP TODO)
- [x] Frame block (light blocks were technical helpers: cut)

## 5. Items
Abyss Metal [x], Nugget, Ammo [x] (+ heavy [x]), Grudge [x], Instant Construction Material, Recipe Paper, Pointer, Target Wrench, OP Tool, Toy Airplane, plus everything in section 3.

## 6. World & misc
- [~] Worldgen: polymetal ore [x] / seabed gravel [x], chest loot TODO
- [~] Hostile ship spawning — wild Destroyer I-class on oceans (hostile, unclaimable, drops loot); more abyssal types TODO
- [ ] Player capability "Teitoku" (admiral data, teams)
- [x] Commands: /shincolle ship <targets> info|refill|heal|level|size|bond|owner|free, /shincolle clearwild, /shincolle spawnwild <type> [size]
- [cut] Player skills / Metamorph (playing as a ship) — not wanted
- [ ] ~20 custom particles (lasers, lightning, emotions, text, team markers…)
- [x] Config options (spawnAbyssals, abyssalSpawnChance, abyssalMaxNearby, mobGrudgeChance, planeRecoverySeconds, fuelUse, buildTime, redeployCostsXp, bondMinutes, timekeeping)
- [x] Hostile mobs rarely drop a Grudge (2%, killed by a player or ship)

## 7. Assets to reuse
- Textures, 174 sound files + `sounds.json`
- Language files: en_US, ja_JP, zh_CN, zh_TW (~840 lines each) — need converting to `.json`
- 71 entity models (code-built) — convert shapes with a script, rewrite animations

## 8. Integrations
- [cut] Metamorph (was a debug dependency)
- [ ] Baubles → Curios (optional, later)
- [ ] Gendustry (`intermod/` folder) — check if still relevant

## 9. Known bugs — do NOT repeat
1. **Timekeeping sound spam when the daylight cycle is off.**
   The sound plays whenever `worldTime % 1000 == 0`. With `doDaylightCycle false`
   the time stops moving, and `/time set day` (1000) or `noon` (6000) are exact
   multiples of 1000, so the check passes every update and the voice line loops.
   Fix: track the last hour played per ship and fire only when the hour *changes*.
   (This source snapshot doesn't even compile at that spot: `getWorldHourTime()`
   doesn't exist and `playTimeSound` takes a `World`, not an hour. The zip appears
   to be a mid-edit copy, not exactly the released build.)
2. **Mobility near zero.** Unconfirmed until tested. Most likely cause: in a formation,
   speed = slowest team member's speed (`getMinMOVInTeam`), and that function
   returns **0** whenever the team list is empty or throws, e.g. right after a
   world load before team members are loaded. Speed then gets clamped to 0 and
   the ship stands still. Fix: never let a lookup failure become speed 0; fall
   back to the ship's own speed.

## 10. Later polish (noted during testing)
- [x] Floating combat text over targets (Dodge / Critical / Double Hit), like the original
- [ ] Summoner ships: Shimakaze summons Rensouhou-chan turrets that fight alongside her
- [x] Hostile boss variants: sizes 0-3 (5% / 0.8% / 0.2%), boss bars on 2-3, more loot, egg drops
- [x] Low / out of ammo and fuel warnings from the ship (to the owner), only when she has nothing left to restock from
- [x] Combat AI: keeps ~60% of her range, backs off, circles the target; sitting ships fire as turrets
- [x] Light shots are real projectiles that can hit whatever is in the way
- [x] Stats panel text placement fine-tuning (rows centered, long values shrink)
- [~] Ocean spawn rates: chance and nearby cap in the config (abyssalSpawnChance 25, abyssalMaxNearby 4)
- [ ] Heavy shell still lands past the target (arc tuning); a skeleton caught in the blast seemed to ignore the hit
- [ ] Heavy shell: port the original ModelAbyssMissile + texture (currently shows the heavy ammo icon)
- [x] Ship name in the screen: dark, no shadow
- [x] Sit poses: Kongou lean-back pose added, knees-up height fixed; Akagi, Kaga, Kirishima, Ka, Ro-500 use their original sit / out-of-fuel poses

- [x] Carriers (Wo, Akagi, Kaga) with fighters/bombers; 19 aircraft equipment items
- [x] Submarines (Ka, Ro-500): submerged on water, torpedoes, anti-sub needed
- [ ] Carrier/sub original sit and out-of-fuel poses (Akagi, Kaga, Ka, Ro-500 use generic poses)
- [ ] Shimakaze + Rensouhou-chan summons
- [ ] Boss-level hostile Shimakaze drops her spawnable unit (egg) when defeated (seen in the original)
- [x] Owner Paper, Training Book, Instant Construction Material, Recipe Paper (Large Shipyard), Target Wrench, Ship Tanks, Toy Airplane, XP Grudge
- [x] Submarines hit submerged targets (3D torpedo runs, shots through water)
- [x] Married ship auras (original effects per ship), Kirishima blinding hits, flares/searchlights at night, no firing through friends
- [x] Marriage Ring powers (Conduit Power in water; 6 marriages: Dolphin's Grace; 12: Fire Resistance)
- [x] Abyssal loot in shipwreck, buried treasure and big ocean ruin chests
- [x] Waypoint -> Crane stops on patrol routes; crane serves ships in turns
- [x] Admiral ship list remembers ships in unloaded areas (no chunk loading, on purpose); hourly voice lines
- [cut] Rideable rigging (Hime mounts) — not wanted
