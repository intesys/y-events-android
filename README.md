# yEvents

[![License](https://img.shields.io/badge/license-Apache%202.0-blue.svg)](LICENSE)
[![Platform](https://img.shields.io/badge/platform-Android-green.svg)](https://developer.android.com)
[![minSdk](https://img.shields.io/badge/minSdk-21-orange.svg)](https://developer.android.com)

A lightweight Android library for **collecting, queuing and delivering analytics-style
events**. Events are buffered in a persistent on-device queue and flushed automatically
when connectivity is available, so nothing is lost while the device is offline.

The transport is pluggable: provide your own send logic, or use the built-in
Retrofit-based sender.

## Features

- **Persistent event queue** — events survive process death (`LogsQueue` / `LogsStorage`).
- **Connectivity-aware flushing** — a `ConnectivityMonitor` drains the queue when the
  device comes back online.
- **Typed event model** — build strongly-typed events with `BaseEvent`, `BaseParameter`,
  `BaseObject` and `BaseDomain`.
- **Pluggable transport** — supply a `sendEventClosure`, or use the embedded
  `RetrofitEventSender` (`useRetrofitSender`).

## Requirements

- Android `minSdk 21`
- Kotlin

## Installation

> ℹ️ The coordinates below are the intended ones for a future public release
> (Maven Central or GitHub Packages).

```groovy
dependencies {
    implementation 'it.intesys.mobile.open.android.yevents:yEvents:1.2.0'
}
```

Until it is published, you can consume the module directly:

```groovy
// settings.gradle
include ':yEvents'
```
```groovy
// app/build.gradle
dependencies {
    implementation project(':yEvents')
}
```

## Quick start

```kotlin
// 1. Create a manager for your event type
val eventManager = EventsManager<ApplicationEvents>(applicationContext)

// 2. Choose a transport — either a custom closure...
eventManager.sendEventClosure = { event ->
    // deliver `event` however you like
}

// ...or the embedded Retrofit sender:
eventManager.useRetrofitSender(
    baseUrl = "https://your-backend.example/",
    path = "events"
)

// 3. Observe queue / connectivity changes (optional)
eventManager.eventsQueueChangedClosure = { size -> /* update UI */ }
eventManager.connectionStatusChangedClosure = { isConnected -> /* ... */ }

// 4. Log events — they are queued and flushed automatically when online
eventManager.logEvent(ApplicationEvents.OneParameterNoDomain("test"))
```

Lifecycle: call `eventManager.pause()` / `eventManager.resume()` from your
Activity/Fragment lifecycle to start and stop connectivity monitoring.

## Defining events

Model your events on top of the `Base*` primitives:

```kotlin
sealed class ApplicationEvents(
    vararg parameters: BaseParameter,
    type: Type,
    eventTags: List<String>
) : BaseEvent(parameters, type, eventTags) {

    class OneParameterNoDomain(domain: String?) : ApplicationEvents(
        BaseParameter.String(key = "domain", value = domain),
        type = Type.error,
        eventTags = listOf("a", "b", "c")
    )
}
```

See the [`app/`](app) demo module for a complete, runnable example.

## Modules

| Module     | Description                                  |
|------------|----------------------------------------------|
| `yEvents/` | The library (this is what you depend on).    |
| `app/`     | Demo app showing typical usage.              |

## Contributing

Contributions are welcome — see [CONTRIBUTING.md](CONTRIBUTING.md) and our
[Code of Conduct](CODE_OF_CONDUCT.md).

## Security

To report a vulnerability, see [SECURITY.md](SECURITY.md).

## License

Licensed under the [Apache License 2.0](LICENSE). Copyright © 2026 Intesys s.r.l.
