# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## 1.0.2

### Changed

- NuclearCraft fission reactor heat sinks cool twice as much, passive and active alike. Linked fuel cells add heat far faster than the shipped sinks could remove it, so reactors that followed every placement rule still overheated. Tooltips, the JEI placement pages and the Reactor Designer show the doubled values
- Changed NuclearCraft Redstone Coolant to use Modern Industrialization Molten Redstone instead of its own Fluid Type

## 1.0.1

### Fixed

- Cheating an item in from JEI with a Create Stock Keeper open disconnected the player. Create built the stock keeper menu on the server with an extra filter slot the client did not have, so the client was sent a slot it could not find. The server now builds the same menu as the client
- Right-clicking a Multidimensional Variant opened nothing, after the call had already taken its chronons. The shop was opened through `/ftbeconomy server-shop open`, which FTB Economy now has under `/ftbeconomyadmin`

## 1.0.0

### Added

- The Mod
