# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Fixed

- Cheating an item in from JEI with a Create Stock Keeper open disconnected the player. Create built the stock keeper menu on the server with an extra filter slot the client did not have, so the client was sent a slot it could not find. The server now builds the same menu as the client (FTBTesting/Testing-Issues#5412)

## 1.0.0

### Added

- The Mod
