# children-assistantor Activity Core — calculation contract

Implementation status: calculation, persistence, session APIs, Daily/Task/Timeline synchronization, trend, Web/Admin and rules/scheduling are connected. Full acceptance evidence is tracked separately in the implementation plan.

Exact sessions use half-open UTC intervals. Each metric unions its own qualifying intervals and rounds to minutes after union. Outdoor basketball contributes to exercise, MVPA and outdoor independently; total activity is not their sum. Activity type classifications will be server-side snapshots so later dictionary changes do not silently rewrite history.

Duration-only entries are estimates: exact union plus estimated durations. Unknown-time entries cannot be deduplicated honestly. Results carry separate activity/screen estimate flags. This is not guaranteed elapsed-time coverage and must be labelled in UI.

Active screen includes educational usage, excludes background exposure. Educational and background unions are separate; these overlapping classifications must not be added to active total. Background-only entries do not establish active screen usage and return null for active/educational metrics. Missing activity and screen domains independently return null, never zero. A nonempty recorded domain can have zero in a nonqualifying dimension (light free play has zero MVPA).

TimeIntervalMergeService and ActivityCalculationService have focused tests for overlapping/nested/adjacent intervals, repeated exact inputs, estimated durations, metric independence, missing domains and learning/background handling. Real MySQL tests also cover session validation, child-local dates, delete/recreate, old/new day recalculation, concurrent family writers and per-metric sample counts.

Explicit zero-screen observations use reportedZero=true, durationMinutes=0, OTHER device/usage, no timestamps and REPORTED_ZERO quality. They establish a valid zero-screen day, not an estimate or invented one-minute session. Positive activity/session durations remain required otherwise. A zero observation is rejected if the day already has positive active-screen usage; later positive observations correctly raise the daily total. Background-only records still do not imply zero active use.

### Reserved provenance and interval constraints

| Quality | Allowed timing representation | Current household writes |
| --- | --- | --- |
| EXACT | Complete local and UTC interval only | Never assigned |
| USER_REPORTED | Complete local and UTC interval only | Parent-entered start/end |
| ESTIMATED | Duration only, all interval fields NULL | Quick entry |
| DEVICE / IMPORTED | Complete interval or duration only | Not exposed; reserved for trusted integrations |
| REPORTED_ZERO | No interval, active-screen observation of zero only | Explicit zero-screen action |

The database rejects partially populated intervals and non-positive interval ordering. DEVICE/IMPORTED with duration only still contributes to `containsEstimates`: provenance does not provide missing overlap information. Exact intervals are unioned regardless of provenance. Recalculation preserves each session's quality; manually editing an imported record through the household API reclassifies its timing quality as USER_REPORTED or ESTIMATED, rather than retaining an unsupported precision claim.
