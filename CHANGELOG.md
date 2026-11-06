# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Changed

- The Cooking for Blockheads Sink no longer offers its water to pipes or machines. It still gives the kitchen unlimited water for its recipes, but it cannot be used as an infinite water source for automation
- A dungeon spawner placed in an era with a `continuum2:dungeon_mobs/<era>` entity tag spawns a mob from that tag instead of a zombie, skeleton or spider. It keeps the vanilla rule of spawning only in the dark, so a torch still stops it. Eras without the tag keep vanilla dungeons (FTBTesting/Testing-Issues#4859)
- Gallimimus is an omnivore now: tame, heal, breed and lure it with anything in the new `#continuum2:omnivore_foods` tag, which holds every vegetable (`#c:foods/vegetable`) and raw meat (`#c:foods/raw_meat`), instead of beef and Golden Steak
- Gallimimus jumps no longer give slow falling, so they land in a normal arc. Fall damage only counts the drop below where it jumped from: a jump on flat ground or uphill never hurts, and jumping off a cliff hurts as much as walking off it
- Gallimimus can drop 5 blocks before taking fall damage, up from 3

### Fixed

- A Hephaestus tool damaged by something other than its own mining or attacking, such as a Farmer's Delight Cutting Board, could be used past Broken until it was deleted. It now stops at Broken like it does everywhere else, and a Cutting Board refuses a broken tool (FTBTesting/Testing-Issues#4856)
- Create Tiers shafts, powered shafts, encased shafts and cogwheels always drew upright or flat whichever way they were placed when Flywheel was off, as it is under Iris shaders. They now face their axis
- Create Tiers gearboxes turned every side the same way as the input instead of reversing like Create's gearbox (FTBTesting/Testing-Issues#4829)
- The AE2 Meteorite Compass found nothing, because the pack turns off meteorite presses and that also removes the Mysterious Cube the compass looks for. It now points at the certus quartz blocks inside an AE2 meteorite crater, and moves on to the next crater once the certus has been mined out. Craters generated before this update are not found
- The Meteorite Compass held in first person did not turn with the player, while the hotbar icon did. Both now point the same way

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

