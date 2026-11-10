# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

yEvents is an Android library (Kotlin) for typed analytics event definitions plus an offline-persistent event queue that flushes when connectivity returns.

Modules:
- `:yEvents` — the library (package `it.intesys.yevents`). This is what gets published.
- `:app` — sample/test-bed app (`it.intesys.yEventUse`) showing how a consumer defines events/domains/objects and wires `EventsManager`. Not published.

## Build & test

All dependencies resolve from `google()`/`mavenCentral()`; no credentials are needed to build. The library has no runtime dependencies besides `kotlin-stdlib` — keep it that way unless a consumer-facing need justifies one.

```bash
./gradlew :yEvents:assembleRelease
./gradlew :yEvents:testDebugUnitTest
./gradlew :yEvents:connectedDebugAndroidTest          # needs device/emulator
./gradlew :yEvents:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=it.intesys.yevents.QueueTests
```

Real tests live in `yEvents/src/androidTest` (instrumented — they need a `Context` for filesystem storage). `TestRunner.kt` defines `ConnectivityMonitorTest`, a `ConnectivityMonitor` subclass that fakes connection state so queue/flush behavior can be tested deterministically.

Toolchain: Gradle 8.13, AGP 8.13.0, Kotlin 1.9.25 — Gradle must run on JDK 17+ (set `JAVA_HOME`). Bytecode target stays Java/JVM 1.8 for consumers. compileSdk 36 (library and app), app targetSdk 36 (Play requirement from 31 Aug 2026), minSdk 21; the library sets targetSdk only via `testOptions`/`lint`. With compileSdk 35+, avoid `removeFirst()`/`removeLast()` on Kotlin lists: they bind to Java 21 `List` methods that crash below API 35. Namespaces live in `build.gradle` (`namespace`), not in the manifests.

## Releasing

Library version is `ext.libraryVersion` in `yEvents/build.gradle`; it is published as that version with coordinates `it.intesys.mobile.open.android.yevents:yEvents`. Version bumps are their own commits (`version X.Y.Z (Convery)`). Feature commits are prefixed with the Jira key (`YEV-NN - ...`).

## Architecture

**Event model (`base/`)** — the library defines only abstract building blocks; consumers declare concrete events as sealed-class hierarchies (see `app/.../AppEvent.kt`, `AppObjects.kt`, `AppDomains.kt`):
- `BaseEvent(eventParameters, type, tags)` — event `name` is the subclass's `simpleName`, so consumer event class names *are* the analytics event names (hence snake_case classes like `select_item`). `consumer-rules.pro` is empty, so a consumer with R8/ProGuard enabled must keep its event class names or they get obfuscated.
- `BaseParameter` — sealed: `String`, `DomainValue` (wraps a `BaseDomain`), `ObjectValue` (array of `BaseObject`, used for Firebase-style `items` params; its `parameterStringValue` is null). Values are nullable to support optional parameters.
- `BaseDomain` — closed set of allowed string values (consumers use sealed classes of `object`s).
- `BaseProperty` / `PropertiesWrapper` / `PropertiesProviderProtocol` — user/global properties exposed as `Map<String, String>`.
- Everything is `Serializable` because events are persisted to disk via Java serialization. Any new type stored in an event must stay `Serializable`.

**Delivery pipeline:**
- `EventsManager<T>` — entry point; `T` is unconstrained (not tied to `BaseEvent`). `logEvent()` enqueues to `LogsQueue`, then triggers a connectivity check; on connection it drains the queue, calling `sendEventClosure` for each event. Actual sending (e.g. Firebase) is the consumer's responsibility via that closure. Events are `poll()`ed (removed from disk) *before* the closure runs, so a failing send loses the event. Only one thread drains the queue at a time (`isSending` guard); other triggers return immediately. Closures run on whichever thread triggered the flush (caller or connectivity callback). `pause()`/`resume()` stop/start connectivity monitoring.
- `yEvents.kt` — shared param-key constants (`kEventsTagsKey`, `kEventsTypeKey`, `kLibraryVersion`) consumers attach when forwarding events, plus `EventManagerProtocol`.
- `LogsQueue<T>` — `java.util.Queue` facade over `LogsStorage` (`iterator()`/`retainAll()` are unimplemented `TODO`s).
- `LogsStorage<T>` — FIFO persisted under `noBackupFilesDir/logs` as chunk files of `numberOfElementsPerChunk` (10) serialized lists, named by `System.nanoTime()` and ordered numerically. When `maxNumOfChunks` (100) is reached, the oldest chunk is dropped. Every operation re-reads from disk (no in-memory cache) under a process-wide lock shared by all instances; dequeue goes through the atomic `pollFront()`. Chunks are written to a `.tmp` file then renamed; empty or undeserializable chunks (e.g. a consumer event class changed between app versions) are deleted when encountered, losing their events but never blocking the queue. `RobustnessTests` covers these cases.
- `ConnectivityMonitor` — uses `NetworkCallback` + legacy `CONNECTIVITY_ACTION` broadcast; methods are `open` so tests can override them.
