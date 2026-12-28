# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## Unreleased

### Fixed

- JustDireThings Time Crystal stage dimension lists now accept `@<era>` entries for every dimension in that era, and `#<tag>` entries for dimension type tags (FTBTeam/FTB-Modpack-Issues#14394)


## 21.1.13

### Fixed

- NuclearCraft machines no longer crash the game when opening a slot in Side Configuration (FTBTeam/FTB-Modpack-Issues#14343)

## 21.1.12

### Added

- Brushing has its own JEI category that lists what each block gives and the chance of each find

### Fixed

- Replication fills tanks already holding the same matter before using empty tanks of equal priority (FTBTeam/FTB-Modpack-Issues#14286)
- Fixed a startup crash caused by a stale Modern Industrialization mixin registration

## 21.1.11

### Fixed

- Increased MKI and MKII EFAB to have 9 inputs so its 7 item input recipes are working and show in JEI correctly 

## 21.1.10

### Fixed

- Modern Industrialization machines no longer stall after a restart on recipes using more than 2.1 billion EU, such as the Paradox Resonator
- The EM Rail Ejector no longer uses up packages the Penrose Sphere doesn't have room for

## 21.1.9

### Fixed

- Nature's Compass can now locate Alex's Caves biomes correctly.

## 21.1.8

### Fixed

- Multiblock controllers placed by the Multibuilder Tool face their structure again on Multibuilder Tool 1.1.33
- Create items carrying a Create Tiers tier show their tier color again on Create Tiers 0.3.1

### Changed

- Removed the Ender IO tank fill fix, which Ender IO 8.2.15 now makes itself
- Removed the Create Tiers gearbox direction, shaft axis and belt shaft source fixes, which Create Tiers 0.3.1 now makes itself

## 21.1.7

### Fixed

- Animal Traps holding an animal can no longer be put in a Time Vault (FTBTeam/FTB-Modpack-Issues#14257)

## 21.1.6

### Fixed

- Javelins from Fossils and Archaeology: Legacy not retaining their item stack after being thrown

## 21.1.5

### Added

- Refined Storage network transmitters now respect era boundaries.

### Changed

- The default spawn chunk radius is now one, so the overworld landing chunk loads before the first player joins.

### Fixed

- Furnaces, blast furnaces and smokers that load in the lobby no longer tick.
- Changing the server view distance no longer resends the lobby to players.
- NuclearCraft anomaly checks skip chunks that are still loading.
- Nature's Compass lists Alex's Caves biomes in the dimensions where they generate.
- Dedicated servers release spark and Via Romana workers after a tick crash.

## 21.1.4

- Made Irregular Implements rain shield work with SimpleWeathers rain

## 21.1.3

### Changed

- Added Modern Industrialization Multiblock Structures support to the multiblock tool

## 21.1.2

### Fixed

- Cheating an item in from JEI with a Create Stock Keeper open disconnected the player. Create built the stock keeper menu on the server with an extra filter slot the client did not have, so the client was sent a slot it could not find. The server now builds the same menu as the client
- Right-clicking a Multidimensional Variant opened nothing, after the call had already taken its chronons. The shop was opened through `/ftbeconomy server-shop open`, which FTB Economy now has under `/ftbeconomyadmin`

## 21.1.1

### Added

- The Mod
