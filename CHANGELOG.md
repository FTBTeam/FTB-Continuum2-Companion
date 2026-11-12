# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- The recipe tree verifier models NuclearCraft's particle accelerators. Beams are `particle:<species>` nodes: a Linear Accelerator with an ion source port, an RF amplifier and an electromagnet starts one from any item or fluid in NuclearCraft's particle source catalog, including sources a pack registers through KubeJS. Target, decay and collision chamber recipes take their beam species as an input and give their particle outputs as nodes, so a beam made in one chamber can feed the next. Energy windows are not modelled, because chained linear accelerators add their gain and a ring reaches any window. `/continuum2 verify why particle <species> <era>` traces a beam
- A `continuum2:first_loot` global loot modifier adds a fixed list of items to the first loot table a player rolls that matches its conditions, then gives the player the entity tag named in its `stage` field so it happens only once. The pack uses it for the first Lost Cities chest each player opens in the Modern era
- `/continuum2 rails map <chunk_radius> [x z]` reads the Lost Cities railway layout around a point, generated or not: one character per chunk for each rail type, a count per type, and `continuum2_rails_map.tsv` with every rail chunk, its type, rail level and floor height. It is the base the Create train network for Lost Cities is planned from
- Create train track generated in Lost Cities railway tunnels joins a Create track graph by itself as its chunks load, so a Train Station can use a line without anyone placing a piece of track first. Building that graph no longer walks into chunks that are not loaded, which used to generate the whole line and hold the server for 30 seconds on the first track a line got. `/continuum2 rails graph` reports the graphs and nodes in the dimension and whether the track you stand on is on one
- `/continuum2 rails sites <chunk_radius> [x z]` plans where the Lost Cities railway needs Create curves: the turns at every bend and three-way split, and a short transition at each change of grade on the ramps up to surface stations, which a train cannot drive as bare slope blocks. It lists each curve's anchors and checks them against the track already in the world, without loading chunks, and writes `continuum2_rails_sites.tsv`
- Lost Cities railway turns and ramps are now drivable by Create trains. As chunks load, the companion writes the planned curves into the track at every bend, three-way split and change of grade, once all the chunks a curve touches are loaded, and clears the three blocks above the track where a curve cuts a tunnel corner. A site is written once per world and never rewritten. `/continuum2 rails graph` also reports how many sites are written and how many chunks are waiting
- Joining generated track to the Create graph no longer starts from a piece of track whose neighbouring chunks are not loaded. Create then loaded those chunks on the spot, which dropped the server to about 1 TPS while a train drove into new ground
- Parked Create trains in Lost Cities: as chunks load, an underground station (`parked_train_station_chance`, 0.06) or a straight tunnel (`parked_train_tunnel_chance`, 0.004) can get a train from the `parked_train/` structure templates of any namespace, placed on a straight row of Create track with five blocks of air above it. Each carriage is glued and none is assembled, so a player assembles it at a Train Station. A chunk is tried once per world
- Every Lost Cities railway line carries two tracks, on rows 5 and 9; the single-track middle stretch between two splits used to sit on row 7 and was cut off from the rest of the network. The `ftb:tunnel_down2` ramp is swapped for `_s12` or `_s18` when the street is 12 or 18 blocks above its base, and Lost Cities' ramp rail pass treats Create track as track
- Lost Cities junctions are real Create junctions. At a three-way split both main tracks and the cross line run straight through on diamond crossings, and four turnouts branch off them: the north track to the cross line northward, the south track to it southward, from both sides. At a bend the single-track line runs straight on and a turnout leads off each way onto the double track, and the plain tunnel next to every junction gets a crossover between its two tracks. The floor under a curve is cleared so its rails show. `/continuum2 rails graph` counts junction nodes
- Lost Cities places no building, park or fountain on a ramp chunk, so an open-cut ramp is never roofed over or flooded

### Changed

- Lost Cities railway lines run between cities that are more than one railway spacing apart. With `railwaysCanEnd` on, Lost Cities only lays a node when a city is one spacing away, so lines between cities further apart, and every line across a sea, stopped in the middle with nothing on either end. A node now also gets its line when there is a city within `railway_city_reach` spacings (6 by default) on both sides of it. Lines still end one node past the last city, so open country and oceans with no city beyond them get no track
- A Lost Cities junction or bend whose neighbour on one side has no railway uses a variant of its part with that side closed, `<part>_closed_<sides>` with the sides in `n`, `s`, `e`, `w` order in the part's own frame, when the pack provides one. Lost Cities lays junctions and the lines beside them from separate city checks, so a junction could open straight into rock. No curve is planned toward a closed side, and `/continuum2 rails map` writes each chunk's direction and closed sides to its TSV
- Replication matter values show in item tooltips without holding Shift
- The Cooking for Blockheads Sink no longer offers its water to pipes or machines. It still gives the kitchen unlimited water for its recipes, but it cannot be used as an infinite water source for automation
- A dungeon spawner placed in an era with a `continuum2:dungeon_mobs/<era>` entity tag spawns a mob from that tag instead of a zombie, skeleton or spider. It keeps the vanilla rule of spawning only in the dark, so a torch still stops it. Eras without the tag keep vanilla dungeons (FTBTesting/Testing-Issues#4859)
- Gallimimus is an omnivore now: tame, heal, breed and lure it with anything in the new `#continuum2:omnivore_foods` tag, which holds every vegetable (`#c:foods/vegetable`) and raw meat (`#c:foods/raw_meat`), instead of beef and Golden Steak
- Gallimimus jumps no longer give slow falling, so they land in a normal arc. Fall damage only counts the drop below where it jumped from: a jump on flat ground or uphill never hurts, and jumping off a cliff hurts as much as walking off it
- Gallimimus can drop 5 blocks before taking fall damage, up from 3

### Fixed

- Lost Cities buildings kept losing wall signs, buttons and other blocks hung on a wall. It checks a block's neighbours before placing the block itself, so a sign placed just before the wall behind it found nothing there and broke. Every wall sign facing north or west in a part's own layout was missing. They stay now. Applies to new chunks
- Fences, iron bars, panes and walls in Lost Cities connected to anything beside them, including ferns, half slabs, signs and chests. They connect like vanilla now, to full blocks and to each other. They also join up across chunk borders, which Lost Cities skipped when the next chunk was not finished yet. Applies to new chunks
- Ground beside a Lost City could rise in jagged ridges that dropped back at every chunk border. Before Lost Cities has checked a chunk for structures it counts a multibuilding chunk as outside the city, so two chunks sharing a corner could lower the ground there to different heights, and each chunk was cut into its own ramp. Each chunk's ground limit is now worked out once and every neighbour uses the same one
- A Hephaestus tool damaged by something other than its own mining or attacking, such as a Farmer's Delight Cutting Board, could be used past Broken until it was deleted. It now stops at Broken like it does everywhere else, and a Cutting Board refuses a broken tool (FTBTesting/Testing-Issues#4856)
- Create Tiers shafts, powered shafts, encased shafts and cogwheels always drew upright or flat whichever way they were placed when Flywheel was off, as it is under Iris shaders. They now face their axis
- Create Tiers gearboxes turned every side the same way as the input instead of reversing like Create's gearbox (FTBTesting/Testing-Issues#4829)
- The AE2 Meteorite Compass found nothing, because the pack turns off meteorite presses and that also removes the Mysterious Cube the compass looks for. It now points at the certus quartz blocks inside an AE2 meteorite crater, and moves on to the next crater once the certus has been mined out. Craters generated before this update are not found
- The Meteorite Compass held in first person did not turn with the player, while the hotbar icon did. Both now point the same way
- The recipe tree verifier asked every Entangled Fabricator Mk III recipe for an energy hatch, including recipes carrying `miei:no_energy`, which run with no power at all. The coke oven, Steam Blast Furnace, LV Energy Hatch and Time Steel are made that way, so the verifier reported all four, and steel with them, blocked in every era. A `miei:no_energy` recipe now needs its machine, anything listed with the machine and its other conditions, but no energy hatch, machine hull or EU ceiling
- The recipe tree verifier read every NuclearCraft Target Chamber recipe as needing only the chamber controller, with no beam at all, and could not read the decay and collision chambers or the 23 target chamber recipes that make only particles. Copernicium-291 read as reachable although its calcium-48 beam has no source item that can be made
- The recipe tree verifier counted an Advanced Rocketry machine as built as soon as its controller could be made, whatever its structure asked for, so the Rolling Machine, Warp Core and Observatory read reachable while their structures wanted blocks the pack hides. It now reads each structure from Advanced Rocketry's own multiblock data and needs a block for every position, for machines and for a verifier seed's gated groups alike, and the run log names any position no block with an item can fill
- Chests, barrels, lecterns, signs and spawners in a Lost Cities building came up empty when it stood in open air or over the sea, such as an offshore platform deck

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

