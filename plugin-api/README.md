# FireEscape plugin API

Versioned AIDL contracts between the launcher and plugin APKs (ADR 0004). Each plugin
class has one bound service, found by the intent action `org.fireescape.plugin.<CLASS>`.
The AIDL sources live in `src/main/aidl`.

## Stability rules

- A contract's major version changes only for breaking edits. The launcher supports two
  majors of a contract at once.
- Within a major, methods are only added at the end of the AIDL interface.
- A plugin declares its contract in service metadata `fireescape.api` (for example
  `spike/1`). A major the launcher does not support is listed as incompatible and never
  bound.
- Calls run off the launcher's main thread under the contract's timeout; a plugin that
  crashes, hangs or answers late never freezes the launcher.

## Published contracts

| Contract | Intent action | Major | Call timeout |
| --- | --- | --- | --- |
| `spike/1` — host-skeleton test contract (M0.5); real classes arrive with M1.x | `org.fireescape.plugin.SPIKE` | 1 | 500 ms |
| `launchsource/1` — launch sources (M1.2): `items()` lists entries, `intentFor(itemId)` yields the intent the launcher starts only on user selection | `org.fireescape.plugin.LAUNCH_SOURCE` | 1 | 2000 ms |
| `contentrows/1` — content rows (M2.3): `cards(locale)` lists cards with required credit text, `intentFor(cardId)` yields the intent the launcher starts only on user selection, `openImage(cardId)` yields artwork bytes | `org.fireescape.plugin.CONTENT_ROWS` | 1 | 5000 ms |
| `catalog/1` — catalog providers (M2.4): `search(query, locale)` and `browse(category, locale)` list titles with required credit text, `categories()` lists what can be browsed; providers that need a key use the user's own key inside the provider | `org.fireescape.plugin.CATALOG` | 1 | 5000 ms |
| `availability/1` — availability resolvers (M2.5): `optionsFor(title…, region)` lists the ways to watch a title, each with the intent that opens it (deep link at the title where a mapping exists, the app's home otherwise); the launcher starts it only on user selection and never plays protected content itself | `org.fireescape.plugin.AVAILABILITY` | 1 | 5000 ms |
| `recommendation/1` — local recommendation providers (M2.6): `propose(request)` returns ranked proposals at the granted data level, each with a required reason and a 0–1 confidence, optionally a tagline and backdrop bytes via `openBackdrop(id)`; external providers arrive with the trusted-publisher rules | `org.fireescape.plugin.RECOMMENDATION` | 1 | 5000 ms |
| `widget/1` — widgets (M2.7): `widgets()` lists what a plugin offers, `value(widgetId)` answers the current plain-text value; the launcher polls on a timer and shows values in header chips that take no focus; a provider that stops answering keeps its last value or hides | `org.fireescape.plugin.WIDGET` | 1 | 2000 ms |
| `idle/1` — idle providers (M2.8): `items()` lists ambient stills or videos, `openMedia(itemId)` yields bytes the launcher shows full-screen while the TV is idle; any remote button leaves idle and returns focus to where it was | `org.fireescape.plugin.IDLE` | 1 | 5000 ms |
| `wallpaper/1` — wallpaper providers (M1.4): `media()` lists still/video items, `openMedia(id)` yields bytes that only decode or play | `org.fireescape.plugin.WALLPAPER` | 1 | 5000 ms |
