# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [21.1.33]

### Added
- Recipe-tree verifier. `/continuum2 verify run <era>` computes everything a player can reach in an era and reports what they cannot, writing `continuum2_verify_<era>.tsv` to the server directory. `run <era> peaceful` re-runs it without hostile-flagged seeds, which is the peaceful-completable check. `verify why` explains the held item, `verify seeds` lists the loaded seed sets. Op level 2, same as the other companion commands. Backs FTBTesting/Testing-Issues#3930, FTBTesting/Testing-Issues#3938, FTBTesting/Testing-Issues#3939 and FTBTesting/Testing-Issues#3946.
- Verifier seed sets, loaded from datapacks at `data/<namespace>/verifier_seed/<era>.json`. They declare what worldgen, loot and mob drops give a player in an era, split into normal and hostile-only entries. Eras accumulate forward, so a modern run includes every prehistoric seed. Ships a vanilla-basics starter for `prehistoric` and empty sets for `modern` and `future` for the pack to fill in.

### Fixed
### Removed
### Changed

## [21.1.0]

### Added
### Fixed
### Removed
### Changed
