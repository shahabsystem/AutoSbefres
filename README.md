# autoSferes (اتواس فرس) — v1.2.1

Bilingual Persian / English Android starter for transparent, user-controlled message workflows.

## v1.2.1 changes
- Full rule management: create, edit, enable/disable, and delete keyword rules.
- Full destination management: create, edit, verify/unverify, and delete recipient entries.
- Room-backed persistence for rules and approved destinations.
- Rule and destination changes are written to the local activity audit log.
- Activity history reads from Room and supports clearing the log.
- No SMS interception, background reading, or automatic forwarding is implemented.

## Privacy and safety
This build intentionally does not request SMS-reading or SMS-sending permissions and does not silently monitor or forward private messages. Rules and destinations are locally managed records for a user-reviewed workflow. The destination screen does not contact saved phone numbers.


