# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- The recipe tree verifier models NuclearCraft's particle accelerators. Beams are `particle:<species>` nodes: a Linear Accelerator with an ion source port, an RF amplifier and an electromagnet starts one from any item or fluid in NuclearCraft's particle source catalog, including sources a pack registers through KubeJS. Target, decay and collision chamber recipes take their beam species as an input and give their particle outputs as nodes, so a beam made in one chamber can feed the next. Energy windows are not modelled, because chained linear accelerators add their gain and a ring reaches any window. `/continuum2 verify why particle <species> <era>` traces a beam
- A `continuum2:first_loot` global loot modifier adds a fixed list of items to the first loot table a player rolls that matches its conditions, then gives the player the entity tag named in its `stage` field so it happens only once. The pack uses it for the first Lost Cities chest each player opens in the Modern era
- Create train network for Lost Cities railways: generated track joins a Create track graph as its chunks load, curves are written at every bend, three-way split and ramp, and junctions are built from diamond crossings, turnouts and crossovers
- Parked Create trains in Lost Cities underground stations and tunnels, from any `parked_train/` structure template (`parked_train_station_chance`, `parked_train_tunnel_chance`)
- `/continuum2 rails map`, `rails sites` and `rails graph`, which report the Lost Cities railway layout, planned curve sites and Create track graphs

### Changed

- The recipe tree verifier credits Oritech's grinding recipes to the Fragment Forge, and drops the Pulverizer, Assembler, Centrifuge, Refinery and Cooler, which the pack removes
- Items pulled by the Hephaestus Magnetic trait hop when a step or block edge stops them, so they climb up to the player (FTBTesting/Testing-Issues#5100)
- Hephaestus Tools Skip Cinematics also skips the Forge Table enter and exit camera move (FTBTesting/Testing-Issues#5096)
- Hephaestus tools gain one tool XP for each point of durability spent on a right click use, such as making paths, stripping logs, or working another mod's block like a chopping block, anvil or cutting board (FTBTesting/Testing-Issues#5092)
- Hoppers and pipes can put a cast into a Hephaestus Seared Casting Table and an item into a Seared Casting Basin, one at a time when the block is empty, and only items some casting recipe takes (FTBTesting/Testing-Issues#5084)
- Replication matter values show in item tooltips without holding Shift
- The Cooking for Blockheads Sink no longer offers its water to pipes or machines. It still gives the kitchen unlimited water for its recipes, but it cannot be used as an infinite water source for automation
- A dungeon spawner placed in an era with a `continuum2:dungeon_mobs/<era>` entity tag spawns a mob from that tag instead of a zombie, skeleton or spider. It keeps the vanilla rule of spawning only in the dark, so a torch still stops it. Eras without the tag keep vanilla dungeons (FTBTesting/Testing-Issues#4859)
- Gallimimus is an omnivore now: tame, heal, breed and lure it with anything in the new `#continuum2:omnivore_foods` tag, which holds every vegetable (`#c:foods/vegetable`) and raw meat (`#c:foods/raw_meat`), instead of beef and Golden Steak
- Gallimimus jumps no longer give slow falling, so they land in a normal arc. Fall damage only counts the drop below where it jumped from: a jump on flat ground or uphill never hurts, and jumping off a cliff hurts as much as walking off it
- Gallimimus can drop 5 blocks before taking fall damage, up from 3
- Lost Cities railway lines run between cities up to `railway_city_reach` railway spacings apart (6 by default)
- A Lost Cities junction or bend with no line on one side uses the pack's `<part>_closed_<sides>` variant of its part when there is one
- No building, park or fountain is placed on a Lost Cities ramp chunk
- The Immersive Engineering Lightning Rod refuses to form, like the Diesel Generator, because it makes power without a Modern Industrialization generator

### Fixed

- Server lag spikes while Lost Cities railways join the Create train network, and when Create track is placed, which got worse the more track the world had
- Holding CTRL no longer stops A, S and D from moving you. A Ctrl binding on the same letter, such as the quest editor's Ctrl+A, only takes over the key where it actually works, in its own screen
- The Oritech augment research screen scrolls vertically, so its bottom row is no longer cut off. Dragging moves the canvas both ways; the mouse wheel scrolls up and down and Shift with the wheel scrolls sideways
- Utilitarian Fluid Hoppers expose their tank, so they chain into each other and pipes can fill and drain them, and one with fluid in it keeps pulling the same fluid from a tank above (FTBTesting/Testing-Issues#5097)
- The Hephaestus Broad Axe fells a whole tree whose logs are different blocks of one species, such as Menril and Enriched Menril logs (FTBTesting/Testing-Issues#5099)
- A bucket or other fluid container used on a full Excessive Utilities drum no longer empties into the world (FTBTesting/Testing-Issues#5098)
- A bucket or other fluid container used on a full Hephaestus seared tank no longer empties into the world (FTBTesting/Testing-Issues#5088)
- The Oritech augment research screen scrolls vertically, so its bottom row is no longer cut off. Dragging moves the canvas both ways; the mouse wheel scrolls up and down and Shift with the wheel scrolls sideways (FTBTesting/Testing-Issues#5104)
- Grass under an ore vein indicator that replaced a snow block was left snowy, so it showed the snowy side texture until the plant was broken (FTBTesting/Testing-Issues#5082)
- Toggling JEI's search of advanced tooltips in a world crashed the client with a stack overflow: NEI Addon's hotkey tips asked JEI for the hovered ingredient while building a tooltip, JEI rebuilt its search index, which builds tooltips, and so on. A nested lookup now returns nothing (FTBTesting/Testing-Issues#5081)
- A Hephaestus tool damaged by something other than its own mining or attacking, such as a Farmer's Delight Cutting Board, could be used past Broken until it was deleted. It now stops at Broken like it does everywhere else, and a Cutting Board refuses a broken tool (FTBTesting/Testing-Issues#4856)
- Create Tiers shafts, powered shafts, encased shafts and cogwheels always drew upright or flat whichever way they were placed when Flywheel was off, as it is under Iris shaders. They now face their axis
- Create Tiers gearboxes turned every side the same way as the input instead of reversing like Create's gearbox (FTBTesting/Testing-Issues#4829)
- The AE2 Meteorite Compass found nothing, because the pack turns off meteorite presses and that also removes the Mysterious Cube the compass looks for. It now points at the certus quartz blocks inside an AE2 meteorite crater, and moves on to the next crater once the certus has been mined out. Craters generated before this update are not found
- The Meteorite Compass held in first person did not turn with the player, while the hotbar icon did. Both now point the same way
- The recipe tree verifier asked every Entangled Fabricator Mk III recipe for an energy hatch, including recipes carrying `miei:no_energy`, which run with no power at all. The coke oven, Steam Blast Furnace, LV Energy Hatch and Time Steel are made that way, so the verifier reported all four, and steel with them, blocked in every era. A `miei:no_energy` recipe now needs its machine, anything listed with the machine and its other conditions, but no energy hatch, machine hull or EU ceiling
- The recipe tree verifier read every NuclearCraft Target Chamber recipe as needing only the chamber controller, with no beam at all, and could not read the decay and collision chambers or the 23 target chamber recipes that make only particles. Copernicium-291 read as reachable although its calcium-48 beam has no source item that can be made
- The recipe tree verifier counted an Advanced Rocketry machine as built as soon as its controller could be made, whatever its structure asked for, so the Rolling Machine, Warp Core and Observatory read reachable while their structures wanted blocks the pack hides. It now reads each structure from Advanced Rocketry's own multiblock data and needs a block for every position, for machines and for a verifier seed's gated groups alike, and the run log names any position no block with an item can fill
- Wall signs, buttons and other wall-hung blocks missing from Lost Cities buildings
- Lost Cities fences, bars, panes and walls connecting to anything beside them, and not joining across chunk borders
- Jagged ridges in the ground beside Lost Cities at chunk borders
- Empty chests, barrels, lecterns, signs and spawners in Lost Cities buildings standing over open air or the sea

## [21.1.35]

### Added

- Firepit build preview: ghost blocks show where hull and floor blocks are missing, and blocks in the way are marked red
- Holding a Modern Industrialization wrench shows the firepit build preview for every firepit nearby, not just the one you're looking at
- Gallimimus gets slow falling for up to 2 seconds when it jumps
- Bone Whistle: calls every tamed Gallimimus you own to you, unless someone is riding it. Only work in the Prehistoric dimension.

### Changed

- Firepit Jade tooltip shows each input and output, time left, and the chamber size
- Gallimimus makes ambient noises less often

### Fixed

- Respawning into an earlier era with keepInventory on also clears Curios slots (FTBTesting/Testing-Issues#4472)

