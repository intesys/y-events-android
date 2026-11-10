# Contributing to yEvents

Thanks for your interest in improving yEvents! This document explains how to build
the project and submit changes.

## Code of Conduct

This project adheres to a [Code of Conduct](CODE_OF_CONDUCT.md). By participating you
are expected to uphold it.

## Getting started

1. Fork and clone the repository.
2. Open it in Android Studio, or build from the command line.

The library module `yEvents` has no external service dependencies. The demo `app`
module uses no private infrastructure.

### Build & test

```bash
# Build the library
./gradlew :yEvents:assembleDebug

# Unit tests
./gradlew :yEvents:testDebugUnitTest

# Instrumented tests (require a connected device / emulator)
./gradlew :yEvents:connectedDebugAndroidTest

# Build the demo app
./gradlew :app:assembleDebug
```

> Note: `google-services.json` is **not** committed (it is git-ignored). The build does
> not require it. If you add Firebase to the demo, copy `google-services.json.example`
> to `google-services.json` and fill in your own values.

## Making changes

- Keep changes focused; one logical change per pull request.
- Match the existing Kotlin style (`kotlin.code.style=official`).
- Add or update tests for behavioral changes.
- Update [CHANGELOG.md](CHANGELOG.md) under the `Unreleased` section.
- Do not commit secrets, API keys, keystores, or `local.properties`.

## Pull request process

1. Create a topic branch from `main`.
2. Ensure the build and tests pass locally.
3. Open a pull request describing **what** changed and **why**.
4. Link any related issue.

## Reporting bugs / requesting features

Use the GitHub issue templates. Include reproduction steps, expected vs actual
behavior, and environment details (Android version, device).
