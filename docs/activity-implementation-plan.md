# children-assistantor — Phase 8 Activity Core V1 progress

Source of acceptance scope: user attachment `5960cdfc-8b49-495d-b885-1e1cb69c479a/pasted-text-1.txt` (111 sections). This document records implementation status, not a reduced replacement scope. Phase 8 is **not complete**.

## Implemented foundation

- V020 adds 8 tables: type dictionary, activity sessions, screen sessions, daily snapshots, reference standards/ranges, family targets and settings. Full schema and Compose initialization use the same migration contents. Historical migrations are unchanged.
- 19 configurable type seeds including all requested types; server-owned activity classification snapshots. Type management API and Admin form support create/edit/disable with ACTIVITY_TYPE_MANAGE and audit.
- UTC interval union utility; separate exercise/MVPA/outdoor/screen/educational/background calculations. Unknown-time estimates have explicit quality flags; missing domains stay null.
- ChildTimeService-based timezone resolution, saved timezone reuse, start-date attribution, future/birthdate/range/DST validation for exact and quick records.
- Server-side intensity evaluator, including explicit UNKNOWN preservation.
- Versioned WHO 2019/2020 reference provider, official source links and age boundaries. No invented outdoor recommendation or numeric 5–17 screen limit.
- Parent-defined target CRUD and reference APIs; central VIEW_ACTIVITY/MANAGE_ACTIVITY family permissions, resource-ID ownership checks, child-row locking and nonoverlapping inclusive target dates. Target edits can clear end date/remark. Audit events recorded.

## Connected business chain (continuation)

- Activity/screen CRUD and paginated/filterable APIs, same-type exact overlap checks, cross-midnight date attribution, preserved type/timezone snapshots and old/new day recalculation are implemented.
- Per-child transaction locks protect simultaneous writers. DailySummaryService owns delta synchronization and per-field source guards; deleting records clears stale owned values while preserving unrelated/manual-only dimensions.
- Daily activity Timeline snapshot updates/removes/restores without per-session noise. The restore-after-logical-delete regression is fixed in the shared Timeline mapper.
- Task comparisons support MIN/MAX/BOOLEAN. Family target tasks and MVPA/total-activity templates use professional metrics; unknown does not complete, manual state survives, completed timestamps remain stable while still compliant, and generated goal values remain snapshots. Existing autogeneration toggle is respected.
- 7/30/90-day trend API includes separate sample denominators/coverage, target attainment, weekly means and activity-type structure, weekday/weekend means and missing-data-aware streaks.
- Course Record as Activity API and explicit confirmation dialog are implemented. Planned course tasks alone never add exercise; actual records carry COURSE source with schedule ID, date/ownership checks and duplicate protection.
- Daily Web disables professional-owned metric editing and shows MAX tasks as used/remaining instead of completion percentage. Frontend production build passed; new interactions still require browser acceptance.

## Further implemented in the current worktree

- Explicit zero-screen observations use REPORTED_ZERO/0 minutes/no timestamps, with positive-record contradiction checks; valid zero differs from no observation.
- Rules and settings support sample-gated low activity, weekday/weekend differences, opt-in screen near/limit/persistent alerts and afternoon outdoor reminders. Existing Daily scheduler integrates per-child cursor batching, daily evaluation markers, task refresh and exception isolation. Rule/Reminder unit tests and real MySQL alert deduplication tests pass.
- Family Activity/Outdoor/Screen, quick and advanced forms, favorites/recent types, history editing/deletion, 7/30/90 trends, target settings, references and Dashboard are implemented. Dashboard shows family attainment and screen remaining/excess, not a screen completion percentage.
- Browser testing caught stale disabled state after saving; remounting the Activity form by tab/save state fixes subsequent screen edits. Trend requests no longer invalidate the page loading generation. Reference null labels say no numeric value, not unrecorded observation.
- Admin types, explicit-child Activity/Screen queries and read-only references are implemented. Browser testing caught Admin main content expanding to table min-content width on mobile; setting min-width:0 plus a bounded scrollable type dialog fixes viewport scaling and inaccessible save controls.
- Required activity-alert-rules.md now documents thresholds, settings, samples, scheduler/dedup, and external-delivery limits.

## Still required before completion

1. Complete a requirement-by-requirement audit of all 111 sections, including API edge cases, family/Admin permission coverage, schema constraints and all named deliverables. Existing green tests alone do not prove the full scope.
2. Exact examples are now implemented and verified: six valid MVPA days, favorite reload ordering and activity deletion. Precise screen entry/overlap, zero-screen/delete recalculation, Course confirmation and VIEWER/PICKUP_ONLY pages have desktop/mobile lifecycle tests. Preserve these assertions in final regression.
3. Extend the current browser regression for the remaining acceptance scenarios and rerun after any further implementation changes; preserve existing Auth/Growth/Daily/Nutrition/Planning/Sleep functionality.
4. Final backend/frontend build against final sources, Docker build when runtime is available, documentation/README/summary evidence refresh and final scope audit. Docker CLI is currently absent; no live Feishu credentials are available.

## Verification so far (2026-09-08)

- Foundation tests: ActivityCalculationTest (9), ActivitySessionTimeTest (6), plus TaskComparison tests and expanded MySQL/API tests covering record lifecycle, concurrent parents, target snapshots, screen maxima, six/seven MVPA target days, independent valid-day counts and course/type snapshots.
- Isolated MySQL full schema and sequential V001–V020 upgrade both succeeded: 70 tables, 20 migration versions; compared column/index definitions have no differences.
- Test databases: `activity_core_v020_20260908`, `activity_upgrade_v020_20260908` and freshly rebuilt `activity_full_chain_20260908`, `activity_upgrade_chain_20260908` on the existing temporary local MySQL, port 13316. Both fresh databases include the current in-development V020 Daily source/comparison columns; full/upgrade columns and indexes still match. No production database changes.
- Full `mvn clean test` against fresh `activity_full_chain_20260908` passed: 176 tests, zero failures/errors/skips. `npm run build` passed. This regression verifies the current business chain, not the still-missing Phase 8 UI/rules/scheduling. New browser interactions and Docker build are not verified yet.

## Historical verification batches (2026-09-08)

- Full backend `mvn clean test` and `mvn clean package`: 192 tests, 0 failures/errors/skips, real local MySQL. This includes current rules/settings/type management and Daily cross-domain scheduler isolation.
- Two newly initialized databases, `activity_acceptance_full_20260908` and `activity_acceptance_upgrade_20260908`, both execute the latest full schema / V001–V020 sequential migrations successfully: 70 tables, 20 versions, column differences 0, index differences 0. These include current zero-screen checks, scheduler markers and type-management permission seeds.
- New Activity E2E: 4/4 passing on Desktop Chrome and Pixel 5. Family flow covers basketball 60 minutes in under 30 seconds, independent outdoor accumulation, screen35/60 completed MAX task, history edit50/60, chart, Daily MAX display, Timeline single snapshot, reminder settings, family target and Dashboard target status. Both desktop/mobile Admin create/disable, explicit-child Activity/Screen queries and read-only source references pass.
- Docker build was attempted again: command unavailable (exit 127). No successful image-build claim or live Feishu-delivery claim.
- Complete currently defined Playwright suite: 20/20 tests passed, no skipped tests, including independent Admin accounts, desktop/mobile Auth/Member/Admin, Growth/Daily, Nutrition, Allergy/Planning, Sleep and Activity. Current frontend production build and git diff whitespace validation passed. Mobile Activity and Admin reference screenshots were visually inspected; wide data tables scroll internally without expanding the page viewport.
- This continuation adds four lifecycle browser cases (desktop/mobile): precise previous-day entry, cross-device interval union, deletion returning to unknown, explicit zero observation, actual-course confirmation, VIEWER/PICKUP_ONLY UI restrictions. All four pass independently. Precise saving now navigates to the server-resolved record date, and destructive/zero confirmation buttons have explicit Chinese labels.
- API malformed date/enum/page parameters and missing explicit Admin child IDs now return HTTP 400, with a real authenticated MySQL integration test. Latest `mvn clean test` and `mvn clean package`: 193 tests, 0 failures/errors/skips; frontend build passes. Combined 24-case browser regression is tracked after its completion, not inferred from separate runs.
- Combined browser regression exposed a rapid-delete race against a stale history row. Delete now holds a busy state through confirmation, persistence and reload; history edit/delete controls are disabled while loading/saving, and tests wait for rendered row counts before the next operation. Total-activity trend/summary and weekly MVPA/outdoor/screen means with sample counts are also exposed in the current UI.
- Full-scope evidence and unclosed requirements are mapped individually in [111-section acceptance audit](activity-acceptance-audit.md), including the remaining future data-quality schema limitation.
- Final combined run for this continuation: **24/24 Playwright tests passed, no skips**, desktop and mobile. The prior rapid-delete race and settings-save/target-dialog disabled-state race were fixed before this run. Latest frontend build passed after both fixes. Backend remains 193/193 passing with clean test/package. This does not close the explicitly unimplemented quality-value reservation or the remaining exact audit examples.

No phase-completion claim is warranted while the remaining gates and full scope audit are pending.

## Current final-source verification (2026-09-08)

- The provenance reservation gap is closed: explicit source/quality enums, database constraints, household anti-spoof HTTP tests, real-MySQL interval/quality tests and documentation agree. External integrations remain out of scope.
- Latest `mvn clean test` and `mvn clean package` each passed all 196 tests across 42 classes, no failures/errors/skips, against `activity_quality_full_20260908`. The new JAR starts and its health endpoint returns 200. Frontend production build passed, with a non-blocking bundle-size warning.
- Latest schema comparison: `activity_quality_full_20260908` versus `activity_quality_upgrade_20260908`, 70 tables/20 versions, identical columns/indexes/CHECKs/foreign keys. A separate untouched full-schema database `activity_seed_full_20260908` was compared with the untouched upgrade database: all 70 tables and 212 seed rows match excluding installation timestamps.
- Final combined browser regression passed 24/24 with no skips, same five workers, original assertions and timeouts. Its first run had 19 passes and 5 desktop timeouts concurrent with a Hikari 2-minute thread-starvation/clock-leap warning; failure traces are retained. The full rerun used temporary process-scoped idle-sleep prevention, without changing product code or test configuration. The failed first run is not counted as passing or a demonstrated product defect.
- Docker CLI and the checked alternative runtimes remain unavailable. `docker compose build` returned 127. No image build or real Feishu group delivery is claimed.
