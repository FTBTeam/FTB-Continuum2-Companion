# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [21.1.35]

### Changed

- Code cleanup and refactor across the whole mod: shared registration, era-check and vault-rule helpers, mixin config plugin so compat mixins skip cleanly when a target mod is absent, and assorted correctness fixes found in a full audit.

### Removed

- The Researchd join message override and its client config; the pack no longer ships Researchd.

