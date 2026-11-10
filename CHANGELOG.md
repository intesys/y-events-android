# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added
- Embedded Retrofit-based event sender (`RetrofitEventSender`, `EventsApiService`) and
  `EventsManager.useRetrofitSender()` helper.
- Open-source project scaffolding: `LICENSE` (Apache-2.0), `NOTICE`, `README`,
  `CONTRIBUTING`, `CODE_OF_CONDUCT`, `SECURITY`, and GitHub issue/PR templates.
- `google-services.json.example` template.

### Changed
- Rebased onto `develop` at 1.2.0. Kept that line's toolchain (Gradle 8.13, AGP 8.13,
  Kotlin 1.9.25, compileSdk 36, Java 1.8), the locked on-disk queue, and the
  edge-to-edge demo. Maven publish credentials are no longer stored in the repo.
- The queue is drained on a single background thread. Callers on the main thread
  are not blocked; other callers wait until the current drain finishes. An event
  is removed only after `sendEventClosure` returns.
- Replaced `jcenter()` with `mavenCentral()`.
- Upgraded toolchain: Gradle 8.9, Android Gradle Plugin 8.6.1, Kotlin 1.9.24,
  compileSdk/targetSdk 35, Java 17. Added `namespace` and removed `package` from the
  manifests (required by AGP 8); pinned `junit` to 4.13.2.
- `EventsManager` now drains the event queue on a background thread, so `sendEventClosure`,
  `eventsQueueChangedClosure` and `connectionStatusChangedClosure` may be invoked off the
  main thread (consumers must marshal UI updates themselves).

### Fixed
- Queue drain no longer runs blocking network calls on the main thread (was throwing
  `NetworkOnMainThreadException` when `useRetrofitSender` was combined with `logEvent`).
- Events are no longer lost when delivery fails: the queue now peeks and only removes an
  event after a successful send, keeping failed events for a later retry.
- A failing `sendEventClosure` no longer propagates an uncaught exception that aborted the
  drain; failures now stop the current drain cleanly and retry on the next connectivity event.

### Removed
- Private `yNetwork` dependency (replaced by the embedded Retrofit sender).
- Private `maven.intesys.it` repository and hardcoded Maven credentials.
- Unused Firebase Analytics dependency and the `google-services` plugin.
- `google-services.json` from version control (now git-ignored).

### Security
- Removed committed Firebase configuration (API keys) from the working tree.
  This repository is a file copy and does not carry the original GitLab history.

## [1.0.10] - Previous internal release

- Last internal (pre-open-source) release of the yEvents library.
