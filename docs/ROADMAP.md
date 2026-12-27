# Numou Backup Roadmap

This status describes implementation in this repository, not target architecture.

## M0 — Repository and architecture foundation
- [x] Establish repository purpose and ownership.
- [x] Define component boundaries and deployment modes.
- [x] Define provider roles, manifest contents, lifecycle, and consistency levels.
- [x] Define restore safety, tenant isolation, verification, and retention guardrails.
- [ ] Register capability in Numou catalog.
- [ ] Add repository CI and documentation checks.

## M1 — Executable core contracts
- [ ] Inspect and align with current Numou Foundation contracts and Quarkus 4.x build conventions.
- [ ] Implement framework-neutral domain types and invariants for plans, executions, artifacts, manifests, restore plans, and verification.
- [ ] Implement source, destination, and key-provider SPIs.
- [ ] Add schema-versioned manifest serialization and compatibility tests.
- [ ] Add idempotency and lifecycle transition tests.
- [ ] Add architecture tests proving domain isolation from provider/runtime dependencies.

Acceptance: clean checkout builds; domain tests pass; no cloud/database SDK leaks into domain; unsupported provider capabilities fail explicitly.

## M2 — First vertical slice
- [ ] Select a database source adapter after inspecting supported Numou deployment baseline.
- [ ] Implement local or S3-compatible destination.
- [ ] Execute full backup, publish manifest/catalog metadata, verify checksums, and restore to isolated target.
- [ ] Test interruption, retry, partial cleanup, and duplicate command handling.
- [ ] Provide reproducible integration-test profile.

Acceptance: documented end-to-end backup and isolated restore works from clean environment and automated tests.

## M3 — Operations and policy
- [ ] Scheduling, retention, dry-run deletion, and execution leases.
- [ ] Metrics, structured logs, health, and notifications through existing Numou contracts.
- [ ] Tenant-aware authorization and negative isolation tests.
- [ ] Catalog query API and runbooks.

## M4 — Production security and resilience
- [ ] Encryption and external key-management integration.
- [ ] Immutable/offline destination and replication.
- [ ] Signed manifests and trust/key rotation procedures.
- [ ] Incremental/differential/PITR only where provider semantics are proven.
- [ ] Restore approval, cutover, and rollback procedures.

## M5 — Disaster recovery and ecosystem integration
- [ ] Automated isolated restore drills and recovery evidence reports.
- [ ] Control-plane recovery and deployment templates.
- [ ] Integrate source services through documented export/import contracts.
- [ ] Register service, modules, APIs, events, and dependencies in Numou catalog.
- [ ] Publish versioned contracts and migration guidance.

Do not build every vendor adapter, a universal UI, distributed atomic restore, or speculative connectors before the first vertical slice is proven.
