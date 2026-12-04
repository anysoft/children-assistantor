# children-assistantor Activity references

Verified on 2026-09-08 against WHO official pages. V020 loads versioned WHO 2019/2020 reference rows. WhoActivityReferenceProvider selects the age-appropriate range, retaining the source, version, retrieval date and DAILY/WEEKLY_DAILY_AVERAGE semantics. The child-scoped reference API uses central family permissions. Database-backed tests cover both ends of every age band and unsupported ages. Family Activity/settings pages and the read-only Admin reference page display metadata; the rule engine consumes per-day age-appropriate references only when a numeric recommendation exists.

| Completed age | Total movement | MVPA | Sedentary screen reference |
| --- | --- | --- | --- |
| < 1 year | No general minute target; interactive movement guidance | No numeric target | Not recommended |
| 1 year | 180 min/day | No separate numeric target | Not recommended |
| 2 years | 180 min/day | No separate numeric target | At most 60 min/day |
| 3–4 years | 180 min/day | At least 60 min/day | At most 60 min/day |
| 5–17 years | No separate total target | Average at least 60 min/day across the week | No numeric limit loaded |

Sources: [WHO 2019 official recommendations](https://www.who.int/news-room/detail/24-04-2019-to-grow-up-healthy-children-need-to-sit-less-and-play-more), [WHO physical activity guidance](https://www.who.int/europe/news-room/fact-sheets/item/physical-activity), [WHO 2020 publication](https://www.who.int/publications/i/item/9789240014886).

Do not convert infant tummy-time guidance into a general exercise target. Do not substitute structured exercise minutes for all movement. The 5–17 MVPA reference is a weekly average, not a daily failure rule. No outdoor-minute standard is loaded. No adult guideline is extrapolated to children. Reference targets and parent-defined goals must remain separately identified, versioned and displayed.

The screen reference describes sedentary screen exposure; software active-screen usage is a reported exposure proxy, not an exact clinical measurement. Education remains counted in the product metric. Unknown data is not proof of compliance. These references support household observation and do not diagnose disease or prescribe treatment.
