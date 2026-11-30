# FireEscape — autonomous decision log

Owner delegation (2026-11-28): "work autonomously making decisions for me. Log the
decisions and I'll review them once we have more of the roadmap delivered."
Each entry: decision, rationale, evidence. Merges and ADR acceptances below happen
under this delegation; earlier milestones (M0.2–M0.5) had explicit per-merge approval.

## D1 · Operate autonomously with this log
- **Decision:** Continue roadmap delivery (M0.6 → M0.7 → M0.8 …) without per-merge
  questions; record decisions here; publish the log as an artifact at checkpoints.
- **Rationale:** Explicit owner delegation; owner reviews after more roadmap is delivered.
- **Boundaries kept:** no GPU-heavy local work while owner games (emulator is CPU-only
  SwiftShader; no LocalAI model loads); privileged commands stay owner-run; no history
  rewrites; PR #7's branch is never force-pushed.

## D2 · M0.5 merged (retroactive record)
- **Decision:** Merged PR #11 (M0.5 plugin host + API v1) after CI green (12/12 L4).
- **Rationale:** Owner approved via dialog just before the delegation; all acceptance
  criteria met; PR #7 metadata models adopted with credit.
- **Evidence:** merge 6e4d958; CI run 46131818679 green.

## D3 · M0.6: adopt PermissionBroker from PR #7, with two extensions
- **Decision:** Adopted PR #7's PermissionBroker + L1 tests (credit in commit/PR);
  extended the allow-list with SPIKE → {NETWORK, INSTALLED_APPS} and added tier-3
  gating (no grants active until TIER3_APPROVAL is stored).
- **Rationale:** Avoids duplicating the other agent's good work; SPIKE is the L4
  grant-flow test vehicle; the acceptance criterion "Tier 3 needs separate approval"
  must be enforced, not just flagged.
- **Evidence:** PermissionBrokerTest 9/9 incl. tierThreeHoldsNothingUntilApproved.

## D4 · Additive AIDL method for the grant-flow test
- **Decision:** Added `receiveInstalledApps(in List<String>)` at the END of
  ISpikePlugin; spike/1 major unchanged.
- **Rationale:** M0.6 L4 needs a real data hand-off to prove grant/withdraw; the
  published stability rule (ADR 0004 / plugin-api README) allows additive methods
  within a major. No real class contract invented ahead of M1.x.

## D5 · Enforcement point and grant persistence
- **Decision:** `PluginHost.callWithGrant` recomputes active grants via the broker on
  every call and delivers nothing when ungranted; grants persist through M0.3's
  SettingsStore via a thin GrantStore (per-package keys).
- **Rationale:** "Withdrawing stops the next call" is guaranteed at the single crossing
  point; reuses the proven settings store instead of a second persistence mechanism.
- **Evidence:** GrantFlowTest L4: granted → "apps:com.example.app"; withdrawn → null.

## D6 · Four new permission-screen baselines committed under delegation
- **Decision:** Recorded PermissionTier0–3.png and committed them without a separate
  owner-review dialog; flagged for owner review in the PR and this log.
- **Rationale:** Definition-of-done item 4 wants owner review of new baselines; the
  autonomy delegation moves that review to the log/PR checkpoint. CI's screenshot
  comment also posts them on PR #12.

## D7 · Tests drive tv Buttons with D-pad + Select, not performClick
- **Decision:** Permission-screen tests use requestFocus + Enter key instead of
  performClick (which did not fire tv-material Button handlers under Robolectric).
- **Rationale:** Matches the acceptance criterion "completable with D-pad and Select
  only" and the observed platform behavior.

## D8 · Merge PR #12 and close PR #7 as superseded — EXECUTED
- **Decision:** After CI green, merged PR #12 (M0.6) and closed PR #7 with a comment
  crediting the adopted models/broker; its remaining content (low-RAM Gradle tweaks)
  was not adopted — unverified memory caps risk CI build stability.
- **Rationale:** Delegation covers milestone decisions; PR #7's value is now in main;
  leaving it open invites conflicts and duplicate work.
- **Evidence:** merge 6459d44; CI run 46141469977 green (13/13 L4); PR #7 closed with
  credit comment.

## D9 · M0.7 signature scheme: SHA256withECDSA (P-256)
- **Decision:** Sign indexes with SHA256withECDSA on P-256, verified via java.security.
- **Rationale:** Native on every Android API level the launcher supports and on the JVM
  (L1 tests), zero new crypto dependencies. Ed25519 rejected: platform support is
  uneven below API 33.

## D10 · Index format: signed envelope over exact payload bytes
- **Decision:** Envelope JSON {alg, key (base64 X.509), payload (index JSON string), sig
  (base64)}; the signature covers the exact payload bytes — no canonicalization
  ambiguity. JSON Schema published at docs/schema/plugin-index.schema.json; a
  hand-written validator in core-model implements it (org.json:json added for JVM
  parsing). OSI-license + https-source rules enforced for every index, stricter than
  the default-index-only criterion.
- **Rationale:** Smallest trustworthy design; no JSON-Schema-validator dependency.

## D11 · Default index is a dev-sample; user indexes trust-on-first-use
- **Decision:** Ship one default index signed with a locally generated dev key
  (keystore outside the repo at ~/.android/fireescape-index-dev.jks, public-convention
  password, clearly marked dev-only — NOT a production key). It lists the spike sample
  plugin (Apache-2.0 + source link). User-added indexes pin the key seen on add (TOFU)
  in the settings store; removing deletes the entry.
- **Rationale:** No reference plugins exist before M1.x; an honest sample keeps the
  format, verification and flows testable now. Production index signing is a later
  owner-run step.

## D54 · setup file scope: rows, overrides and pack — grants stay home
- **Decision:** The M2.9 setup file carries version, pack id, per-row setups and manual
  overrides — exactly the M2.1/M2.2 state — as JSON validated against the published
  schema docs/schema/setup.schema.json. Grants are deliberately excluded: permissions
  are trust, and trust is re-approved per device, never ported in a file. The file
  lives in the launcher's external files dir as fireescape-setup.json (adb/USB
  reachable, editable on a PC or phone); import validates the whole file first and on
  any failure shows a message and leaves the current setup untouched.
- **Rationale:** "The whole setup as a file" means the row setup the user tuned;
  carrying grants would let a file silently grant network or data access, against the
  permission model (M0.6). Validating before applying is the only way to honour
  "invalid file leaves the current setup unchanged".
- **Evidence:** SetupCodecTest L1 (round trip + nine invalid fixtures naming the
  problem); SetupScreenTest L2; SetupScreen.png L3; SetupFlowTest L4 (export, wipe
  settings, import, same setup back, home usable).

## D52 · M2.7 opened — PR pending at log time
- **Decision:** Opened the M2.7 widgets PR after the full local suite (36/36 L4 incl.
  WidgetKillTest and the kit widget rules). Merge follows once CI is green.
- **Evidence:** local L4 XML 36/36; PR checks running.

## D53 · idle/1: overlay above composed shelves, whole-press consume, force-idle seam
- **Decision:** idle/1 = items() + openMedia(id), bytes-only like wallpaper/1. The idle
  overlay renders above the shelves while they stay composed, so leaving idle returns
  focus to where it was for free (L2 + L4 assert it). The button that leaves idle is
  consumed whole (KeyDown and its KeyUp) at both the activity dispatch and the screen
  root preview, so it never also activates the tile underneath. The timeout is 5 min
  (IdlePolicy, pure L1); a FORCE_IDLE broadcast receiver is the test seam for L4.
- **Rationale:** "Any remote button leaves idle and returns focus to where it was" is
  the acceptance criterion; keeping shelves composed is the only way to restore focus
  exactly without a focus-bookkeeping API. Consuming the whole press closes the
  double-fire found in L2 (exit counted twice, tile activated by the leaving button).
- **Evidence:** IdlePolicyTest L1; IdleFocusRestoreTest L2; IdleScreen.png L3;
  IdleFlowTest L4 (forced idle shows the ambient still, one button leaves, focus back
  on the tile, next Select opens it).

## D50 · M2.6 merged — EXECUTED
- **Decision:** Merged PR #27 (M2.6 recommendations + hero) after both CI checks green.
- **Evidence:** merge on main; roadmap M2.6 Done.

## D51 · widget/1: polled text values, non-focusable header chips, last-value cache
- **Decision:** widget/1 = widgets() + value(widgetId) returning plain text. The
  launcher polls every 60 s off the main thread under a 2 s timeout and renders values
  as header chips beside the home title. Chips carry no focus modifier (the D-pad can
  never land on them or be stolen by them — L2 asserts the widget node has no Focused
  semantics at all). Values are cached per plugin/widget: a provider that stops
  answering keeps its last value; a widget that never answered is hidden; neither case
  blocks the home screen.
- **Rationale:** Acceptance criteria demand no focus stealing and graceful staleness.
  Plain text keeps widgets info, not app surfaces (richer content belongs in content
  rows), and a 2 s timeout keeps a dead provider from ever delaying the header.
- **Evidence:** WidgetContractTest L1; WidgetFocusTest L2; HeaderWidgets.png L3;
  WidgetKillTest L4 (force-stop the provider: last value stays, home stays usable);
  KitTest widget rules on the reference plugin.

## D47 · M2.5 merged — EXECUTED
- **Decision:** Merged PR #26 (M2.5 availability resolvers) after both CI checks green.
- **Evidence:** merge on main; roadmap M2.5 Done.

## D48 · recommendation/1 v1 is local-only; hero = top proposal by confidence
- **Decision:** recommendation/1 = propose(RecommendationRequest(dataLevel, locale,
  limit)) + openBackdrop(id). Proposal carries id, title, year, kind, required reason,
  confidence (0..1 enforced by validation), tagline, hasBackdrop. The launcher computes
  the request's data level with PermissionBroker.dataLevelFor(isExternal = false) from
  stored grants, orders proposals by confidence across providers, shows the reason on
  every card, and fills the hero slot with the top proposal — falling back to the theme
  surface (title + tagline on a scrim) when it carries no backdrop. The hero takes no
  focus, so D-pad flows are unchanged. External providers stay out until M3.1/M3.2.
- **Rationale:** "Hero source and confidence scale" are open decisions in the roadmap;
  top-by-confidence with a 0..1 scale is the smallest rule that matches the concepts
  page, and a display-only hero keeps the focus engine untouched. Reasons are required
  by validation so "each proposal shows its reason" is enforced, not hoped for.
- **Evidence:** RecommendationContractTest L1; PermissionBrokerTest covers level
  derivation; RecommendationHero*.png L3 (with and without backdrop);
  RecommendationDataLevelTest L4 (CANDIDATE_POOL with no grant, PLUS_WATCH_HISTORY
  after granting, reasons displayed, hero present).

## D49 · Test grants are written through the shared process, not run-as shell
- **Decision:** L4 tests that need a stored grant append the settings line through
  java.io.File on rule.activity.filesDir, because instrumentation runs in the launcher
  process; executeShellCommand does not run a shell, so run-as + sh -c redirections
  silently no-op (observed: the grant never landed and the level never rose).
- **Why:** executeShellCommand passes the string without shell interpretation (same
  reason semicolon chaining fails, D-log M0.3 era); quoting tricks are invisible
  failures that cost an hour here.
- **How to apply:** For file writes in L4, prefer in-process IO or single-command
  run-as; reserve executeShellCommand for one-shot binaries (pm, input, rm).

## D44 · M2.4 merged — EXECUTED
- **Decision:** Merged PR #25 (M2.4 catalog + search) after both CI checks green.
- **Evidence:** merge on main; roadmap M2.4 Done.

## D45 · availability/1: options carry intents; mappings stay in the resolver
- **Decision:** availability/1 = optionsFor(titleId, titleName, year, kind, region)
  returning WatchOption(id, service, kind, intent). The intent is a deep link at the
  title where the resolver has a mapping, the app's home otherwise; the launcher starts
  it only on user selection (BAL, same pattern as launchsource/1). Deep-link mappings
  live in the resolver plugin; the contract publishes a template filler
  ({id}/{name}/{year}, URL-encoded) instead of a launcher-hosted mapping store. The
  public mapping repository stays a later ecosystem step.
- **Rationale:** "Where the mappings live" is an open decision in the roadmap with a
  leaning to a public repository; shipping the filler now keeps resolvers
  interoperable without the launcher owning data it cannot maintain. Options carrying
  intents keeps opening content out of the launcher (it never plays protected content).
- **Evidence:** AvailabilityContractTest L1 (rules + template filling incl. encoding
  and missing-variable errors); KitTest availability rules; AvailabilityFlowTest L4
  (select result → options → deep link opens the spike app; Back home).

## D46 · Android regex is stricter than the JVM: escape both braces
- **Decision:** Template placeholder regex is "\\{([a-z]+)\\}"; both braces escaped.
- **Why:** Android's java.util.regex rejects a lone '}' (PatternSyntaxException in
  AvailabilityContract's static init → ExceptionInInitializerError on first validate
  on-device) while the OpenJDK JVM accepts it, so L1 passed and only L4 caught it.
- **How to apply:** Any new regex in shared code gets L4 coverage or sticks to
  constructs both runtimes accept; kit rule failures now name the underlying
  exception class and message instead of a bare "invalid" line.

## D41 · M2.3 merged — pending CI at log time
- **Decision:** Opened PR #24 for M2.3 after the full local suite (L1 5/5 contract,
  L2/L3 unit suite, L4 28/28 incl. ContentRowsTest and the kit's contentrows rules).
  Merge follows the standing delegation once CI is green; recorded here up front
  because the next milestone starts stacked on this branch.
- **Evidence:** local L4 XML 28/28; PR #24 checks running.

## D42 · catalog/1 scope: metadata-only v1, keys stay in the provider, merge by name+year+kind
- **Decision:** catalog/1 = search(query, locale) + categories() + browse(category,
  locale); CatalogTitle carries id, name, year, kind (movie|show) and required credit.
  No artwork in v1 (additive method later within major 1, per the stability rule).
  Providers that need an API key use the user's own key inside the provider: no key
  parameter exists on the contract and the launcher stores none. The launcher merges
  per-provider lists dropping duplicates by normalized name + year + kind, keeping the
  first provider's entry (provider order = discovery order).
- **Rationale:** Acceptance criteria need search + browse + merging + own-key rule;
  artwork and ratings are not required and would widen the parcel and the kit now.
  A key-free contract is the only honest way to satisfy "the project ships no keys".
- **Evidence:** CatalogContractTest (validation + merge), KitTest catalog rules on the
  reference plugin, SearchFlowTest L4 (keyboard typing, merged results, Back home).

## D43 · Search entry: a fixed one-tile shelf above the scheduled rows
- **Decision:** Home shows a fixed "Search" shelf with one tile (tag search_entry) that
  opens SearchActivity; it is not a row slot, so it never participates in M2.1/M2.2
  scheduling or the row editor (editor row indexes stay slot-based). The search screen
  has its own on-screen D-pad keyboard (no IME), because the emulator IME swallows
  D-pad events and a TV remote has no keyboard.
- **Rationale:** Keeps scheduling semantics untouched while giving search a discoverable
  entry; avoids IME interference observed since M0.7.
- **Evidence:** SearchScreenTest L2 (typing + D-pad moves), SearchResults.png L3,
  SearchFlowTest L4.

## D38 · M2.2 merged — EXECUTED
- **Decision:** Merged PR #23 (M2.2 row setup) after both CI checks green (screenshot
  compare + emulator run 46322972550, 26/26 L4).
- **Evidence:** merge f9fd394 on main; roadmap M2.2 Done.

## D39 · contentrows/1 contract shape: launchsource pattern + credit + artwork bytes
- **Decision:** contentrows/1 = `cards(locale)` + `intentFor(cardId)` + `openImage(cardId)`
  (ParcelFileDescriptor). Credit text is a first-class field on ContentCard and the
  launcher always displays it when non-blank (scrimmed overlay on artwork, muted line
  on text cards). Contract timeout 5 s because openImage may fetch artwork; cards()
  itself must be fast. Bundled packs gain a `content` row slot after `launchsource`,
  so content rows participate in M2.1/M2.2 scheduling and editing like any binding.
- **Rationale:** The BAL restriction found in M1.4 means plugins may not start
  activities, so selection intents are started by the foreground launcher exactly as
  launchsource/1 does. Bytes-only artwork follows the wallpaper/1 precedent. "Credit
  travels with data" is an ecosystem rule in the proposal, and the acceptance
  criterion requires the credit to be displayed.
- **Evidence:** L1 ContentRowsContractTest; L3 ContentRow.png; L4 ContentRowsTest
  (credit displayed, nothing opens on listing, selection opens, Back returns);
  conformance kit contentrows rules pass on the reference plugin.

## D40 · Reference content rows: offline sample feed, artwork generated at runtime
- **Decision:** New `reference-content-rows` APK ("Featured Cards") with three static
  cards. Artwork PNGs are generated into cacheDir on first openImage (no binary
  assets committed). One card targets TV settings through the candidate-chain pattern
  so the L4 test can prove open-on-select deterministically; the other two target
  project URLs and degrade gracefully where no handler exists.
- **Rationale:** Keeps the sample offline and license-clean; deterministic L4 without
  depending on a browser existing on the Google TV image.

## D37 · Manual override length: until the next schedule change
- **Decision:** A manual override (row pin) lasts until the next schedule change:
  pinning records a signature of every binding's current priority; the override is
  dropped as soon as the recomputed signature differs (OverridePolicy, core-model).
  This resolves the roadmap's open "override length" decision, matching the concepts
  page wording ("pins a binding into a row until the next schedule change").
- **Long-press:** Select long-press is detected from key repeat count / isLongPress on
  the native key event; click moved to key-up so a hold never double-fires.
- **Test hygiene:** RowEditorFlowTest wipes persisted settings in @BeforeClass — an
  override left by an earlier run silently inverted the row order and stacked pins.
- **Evidence:** L1 expiry tests; L4 long-press (injected --longpress keyevent) opens the
  editor, pin reorders live, order survives activity recreate.

## D36 · Release-suite CI fix
- **Decision:** testBuildType is env-driven: TEST_BUILD_TYPE=release only in the alpha
  release workflow (connectedReleaseAndroidTest then exists and the instrumentation APK
  is signed with the alpha key, matching the app); all other workflows keep debug.
- **Why:** the first alpha run signed and uploaded the APK successfully but failed at
  the L4 step: AGP only creates connected<testBuildType>AndroidTest and defaults to
  debug, so connectedReleaseAndroidTest did not exist ("Task not found").
- **Evidence:** release run 46250922494 failure log; fix PR to follow with a green run.

## D35 · M2.1 engine design and naming
- **Decision:** New schedule-aware core type `RowBinding` + `RowFiller` (priority
  schedules with day sets and midnight-crossing windows, confidence floor/tie-break/
  title-order only, unused bindings never asked). M0.1's `Binding`/`RowResolver` kept
  untouched for compatibility. Schedules evaluated in java.time local time so DST
  spring-forward gaps and fall-back overlaps resolve deterministically (tested).
  Launcher shelf ordering now flows through the engine; pack row slots become bindings
  with default priorities until M2.2 editing lands.
- **Evidence:** L1 13/13 incl. concepts example table, midnight window, DST both edges,
  zero-calls-below-last-row; L3 three times of day; L4 24/24.

## D32 · M1.4 merged — EXECUTED
- **Decision:** Merged PR #19 after CI green (24/24 L4, run 46249820496).
- **Evidence:** merge 88465d4; roadmap M1.4 Done.

## D33 · Alpha signing key: dedicated key in GitHub secrets, never in repo
- **Decision:** Generated a dedicated 2048-bit RSA alpha keystore at
  ~/.android/fireescape-alpha.jks (outside the repo) with a random password; stored
  base64 keystore + passwords + alias as four GitHub Actions secrets via a visible
  script; values never printed or committed. CI release workflow decodes the keystore
  per run, signs assembleRelease, verifies with jarsigner, uploads the APK, and runs
  the full L1-L4 suite on the release build on the emulator.
- **Rationale:** M1.5 requires a CI-produced signed release with the key out of the
  repo. A dedicated alpha key (not a personal/release key) limits blast radius; owner
  can rotate or replace it before any public release.
- **Owner review:** secrets exist in repo settings; rotate before a production release.

## D34 · M1.5 marked Partial: device-week cannot be met here
- **Decision:** Deliver M1.5's CI-signed release + install docs now; mark the milestone
  Partial in the roadmap. The "week on a real Google TV device without crash or
  lost-focus bug" criterion stays open: no TV hardware in the fleet and a week cannot
  be compressed. M2 does not depend on M1.5, so delivery continues.
- **Rationale:** Honest status over a false Done; owner reviews tomorrow and can supply
  hardware or accept the emulator-only evidence.

## D31 · M1.4 design: bytes-only media, runtime-encoded sample video, death-signal fallback
- **Decision:** wallpaper/1 = media() list + openMedia(id) returning a ParcelFileDescriptor;
  bytes only decode or play, never execute. Reference plugin encodes its 2 s sample MP4
  on first use (MediaCodec/MediaMuxer) so no binary video asset or network is needed.
  Launcher plays via Media3 ExoPlayer + FileDescriptorDataSource. Fallback to theme
  background on load failure, empty media, player error, AND provider process death —
  the last via PluginHost.onDisconnected, because an opened fd survives process death
  (observed: force-stop alone did not stop playback). Wallpaper contract timeout 5 s
  for first-use encoding. SDK 37.1 jar strips MediaMuxer format constants; use literal 0
  (MUXER_OUTPUT_FORMAT_MPEG_4) with a comment.
- **Evidence:** L4 uninstall→fallback, install→still, select→video, force-stop→fallback;
  kit wallpaper rules pass; L3 still + fallback baselines.

## D30 · M1.3 merged — EXECUTED
- **Decision:** Merged PR #18 after CI green (23/23 L4, run 46248559461).
- **Evidence:** merge on main; roadmap M1.3 Done.

## D29 · Wallpaper compatibility decision (was "Still open" in the proposal)
- **Decision:** Define our own `wallpaper/1` contract for M1.4 (ordered media list:
  source, title, credit, duration — proposal Appendix A). Defer a Projectivy-compatible
  binder adapter to a post-M2 milestone. Adopt only the *concept* of a JSON media list
  for the reference plugin's input, written from scratch.
- **Evidence gathered (owner review tomorrow):**
  - Projectivy sample `spocky/projectivy-plugin-wallpaper-provider`: **Apache-2.0**,
    AIDL bound service, `getWallpapers()` + Event/updateMode metadata. License-safe to
    interoperate later; not needed for M1.4 acceptance.
  - `theothernt/AerialViews`: **GPL-3.0** → no code/schema copying into this Apache-2.0
    project; supports JSON/CSV feeds and HLS (.m3u8), not M3U playlists.
- **Why:** M1.4 criteria need our own contract + reference plugin; compatibility is an
  ecosystem bonus with real scope (second discovery path + foreign AIDL). Deciding now
  unblocks M1.4; the deferral is reversible and license-checked.
- **Follow-up:** update the proposal's "Still open" row to Decided (both HTML copies)
  in the M1.4 PR.
- Sources: https://github.com/spocky/projectivy-plugin-wallpaper-provider ,
  https://github.com/theothernt/AerialViews ,
  https://raw.githubusercontent.com/theothernt/AerialViews/master/LICENSE

## D28 · M1.3 pack rules and live-switch mechanism
- **Decision:** Pack schema published; validator rejects executable content anywhere in
  the JSON tree (forbidden keys incl. script/code/exec/dex/intent/activity; javascript:
  and data:text/html string values) and enforces WCAG contrast >= 4.5 for text on
  background AND surface (tile labels sit on surface). Bundled: dark-default, sea-glass
  (background PNG generated via a visible jshell script). Live switch via
  SELECT_THEME broadcast -> ThemeManager.select (validate + persist) -> recompose;
  invalid packs keep the current theme. Row slots order shelves (apps, launchsource).
- **Why:** Tier 0 must be declarative-only by construction; contrast on surface matters
  because tile text sits on surface, not background. Broadcast switch gives a testable
  no-restart path before the M2.3 settings UI exists.
- **Evidence:** L1 12/12, L3 both packs, L4 install-from-file + live switch + evil-pack
  rejection; baselines re-recorded where the themed HomeScreen shifted pixels.

## D27 · M1.2 merged — EXECUTED
- **Decision:** Merged PR #17 after CI green (22/22 L4, run 46247879244).
- **Evidence:** merge on main; roadmap M1.2 Done.

## D24 · launchsource/1 shaped before release: plugin returns Intent, launcher starts it
- **Decision:** `intentFor(itemId)` returns an Intent (or null); the foreground launcher
  starts it on Select. Shaped while v1 was still unmerged, so no breaking change shipped.
- **Why:** Android background-activity-launch rules silently block startActivity from a
  bound-service plugin process (observed: no launch, no exception). The launcher is
  foreground and allowed. "Items open only on user selection" still holds: the intent is
  fetched and started solely inside the tile's Select handler.
- **Evidence:** L4 LaunchSourceTest; logcat showed BAL-blocked start before the change.

## D25 · Reference plugin resolves a candidate intent chain
- **Decision:** Settings Shortcuts reference tries standard Settings actions first, then
  explicit com.android.tv.settings components (DisplaySoundActivity, AboutActivity,
  MainSettings), returning the first that resolves.
- **Why:** the Google TV image does not register android.settings.DISPLAY_SETTINGS etc.
  (ActivityNotFoundException observed); real TV images differ, so resolution is runtime.

## D26 · L4 presses Back until home for deep-linked settings
- **Decision:** LaunchSourceTest presses Back up to 5 times until the launcher is
  foreground, instead of asserting one Back.
- **Why:** deep-linked TV settings pages pop within their own task first (observed: one
  Back stays in com.android.tv.settings). Repeated Back is the real user path home.

## D23 · M1.1 merged — EXECUTED
- **Decision:** Merged PR #16 after CI green (20/20 L4, run 46243810405).
- **Evidence:** merge on main; roadmap M1.1 Done; Phase 1 started.

## D22 · M1.1 design: leanback query, live receiver, Select-key activation
- **Decision:** Built-in launch source = MAIN + LEANBACK_LAUNCHER query (manifest
  `<queries>` added), minus the launcher itself, deduped and label-sorted (AppList, L1).
  Row refreshes via a PACKAGE_ADDED/REMOVED/REPLACED receiver — no restart. Tiles
  activate on D-pad Select through onPreviewKeyEvent; `clickable`/performClick semantics
  proved unreliable under this Compose BOM (focus and click actions misbehaved in
  Robolectric and on-device), so activation is explicit key handling plus an onClick
  semantics action. Stable per-app test tags (`app_<package>`); placeholders keep
  positional tags. The spike sample gains a launchable TV entry (SpikeLaunchActivity)
  so L4 installs/opens/uninstalls a real test app and asserts live row updates.
  `.gitignore` now ignores apksigner `*.idsig` sidecars.
- **Evidence:** L1 AppList 4/4, L2 TileClick 2/2, L4 AppsRowTest (uninstall → row
  empties, install → row shows, Select → app foreground, Back → launcher, uninstall →
  row empties); full suite 20/20; new AppsRow.png baseline.

## D21 · Website progress tracker + demos merged — EXECUTED
- **Decision:** Merged PR #15 after CI green (19/19 L4, run 46182789755): progress page
  (21-milestone tracker, test layers, three emulator demo videos), index-screen TV D-pad
  fixes, spike sample capabilities, debug-only cleartext manifest.
- **Evidence:** merge on main; site builds 12 pages; videos base-path aware.
- **Open investigation (from D18/D19):** why the debug manifest's cleartext flag did not
  reach the installed package, and the emulator's index-fetch path; needed for a future
  live add-by-URL demo.

## D17 · Spike sample declares capabilities for a meaningful permission demo
- **Decision:** spike/1 service metadata now declares `network,sees_installed_apps`.
- **Rationale:** the permission screen demo needs declared capabilities to show; the
  sample is the reference plugin. No test asserted empty capabilities; 19/19 L4 still green.

## D18 · Debug-only cleartext allowance (anomaly noted)
- **Decision:** added launcher/src/debug/AndroidManifest.xml with
  usesCleartextTraffic=true so debug builds can fetch a local test index; release keeps
  the platform default.
- **Anomaly:** the installed debug package did not show ALLOW_CLEAR_TEXT in dumpsys and
  the fetch never reached the local server (also via adb reverse). Root cause unconfirmed;
  left as an open investigation, not blocking (see D19).

## D19 · Index demo shows management of a seeded user index, not live add
- **Decision:** the indexes video shows a user index (seeded through the app's own
  settings-store format with the dev index public key pinned — the same state a
  successful add produces) removed live with D-pad + Select. The live add-by-URL fetch
  is not demoed: the emulator's IME owns the D-pad while visible and the cleartext/NAT
  path failed (D18). Add-by-URL remains covered by L2 screen tests.
- **Rationale:** ship an honest, working demo now; page caption states exactly what the
  recording shows. Open item: investigate debug-manifest merge + emulator fetch path for
  a future live-add demo.

## D20 · Index screen TV UX fixes found while recording
- **Decision:** vertical layout (Add below the URL field) and vertical D-pad presses
  escape the text field (onPreviewKeyEvent hides the keyboard and moves focus). A focused
  Compose text field otherwise consumes every D-pad direction for its cursor, trapping
  TV users.
- **Evidence:** L2 tests green; on-device UI dumps show focus reaching Add/Remove; the
  recorded demo completes the remove flow.

## D16 · M0.8 merged — M0 PHASE COMPLETE
- **Decision:** Merged PR #14 after CI green (19/19 L4, run 46143253345).
- **Evidence:** merge on main; roadmap M0.1–M0.8 all Done.
- **Review pointers for the owner:** D6 (permission baselines), D8 (PR #7 closure),
  D11 (dev-sample index key), D13 (install permission seam) are the judgment calls
  most worth a second look. Next phase: M1.1 installed apps (depends on M0.3).

## D14 · M0.7 merged — EXECUTED
- **Decision:** Merged PR #13 after CI green (17/17 L4, run 46142603403).
- **Evidence:** merge 246ca00.

## D15 · M0.8 kit design: independent module, broken sample under its own action
- **Decision:** New `conformance-kit` Android library (depends on plugin-api +
  core-model, not on the launcher) with a pure ConformanceReport (L1) and a MockHost
  that binds a plugin service directly and checks spike/1 rules (bind, api-version,
  describe, echo) under timeouts. The deliberately broken sample lives in the spike
  APK as BrokenSpikeService under action SPIKE_BROKEN (declares spike/1, reports
  version 2) so discovery-based tests of the good sample are unaffected. KitTest runs
  in the existing emulator CI workflow, satisfying "each reference plugin's CI runs
  the kit" (spike is the only reference plugin so far).
- **Rationale:** The kit must run plugins without the launcher; a separate module
  proves that. Rule names appear in failure messages per the acceptance criterion.

## D13 · Install permission seam: stage in-app, commit privileged
- **Decision:** PluginInstaller splits stage() (sha256 + package + signing-cert checks,
  session write) from commit. The launcher holds no INSTALL_PACKAGES, so production
  flows hand the staged session to the system installer UI; the L4 test proves the
  install on the emulator with a shell-owned `pm install-create/write/commit` (exactly
  what adb does) after our gate stages and validates. Sessions belong to their creator,
  so shell cannot commit an app-created session — observed and worked around.
- **Rationale:** Keeps the security gate in our code and tested, without pretending a
  non-privileged launcher can silently install other packages.
- **Evidence:** IndexInstallTest 4/4 (install via test index, wrong-key refusal,
  sha-mismatch refusal, default index pinned-key verification).

## D12 · Update rejection compares Android signing certificates
- **Decision:** PluginInstaller compares the installed package's signing certificates
  with the incoming APK's (PackageManager GET_SIGNING_CERTIFICATES on both) and refuses
  mismatches; APK sha256 checked against the index entry. A wrong-key fixture APK
  (spike re-signed with a generated test key) is committed as an androidTest asset.
- **Rationale:** Matches the criterion "update signed with a different key is refused";
  fixture keeps the L4 test deterministic and offline.
