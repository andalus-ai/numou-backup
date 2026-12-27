# Architecture Overview

## Purpose and ownership
Numou Backup coordinates capture, storage, cataloging, verification, retention, and restoration. It is not the owner of business data. Each source system defines its application-consistent export and import semantics and remains responsible for its domain invariants.

## Deployment modes
The same contracts should support embedded/library composition, a standalone service, and a central control plane with local workers. Deployment topology must not change domain semantics. Workers receive narrowly scoped, expiring execution grants.

## Logical components
| Component | Responsibility |
|---|---|
| Backup Domain | Plans, executions, artifacts, manifests, restore plans, lifecycle invariants |
| Application Services | Use cases, authorization, idempotency, orchestration |
| Provider SPI | Source, destination, and key-management extension contracts |
| Source Adapters | Database-native dumps/snapshots, object capture, application export |
| Destination Adapters | Local, S3-compatible, cloud, offline/removable media |
| Catalog | Manifests, locations, lineage, retention and verification metadata |
| Scheduler | Trigger due plans; never acts as authorization |
| Restore Coordinator | Preflight, staging, approval, execution, validation, cutover |
| Verification | Checksums, manifest validation, isolated restore drills |
| Runtime/API | Transport, authentication integration, health, metrics, composition |

## Backup workflow
1. Validate caller, tenant scope, source registration, policy, and requested operation.
2. Resolve provider capabilities and required consistency level.
3. Acquire execution lease and idempotency key.
4. Capture a consistent source snapshot or application export.
5. Stream artifacts to destinations; do not load entire backups into memory.
6. Verify integrity and finalize a versioned manifest.
7. Publish catalog completion only after required durability and verification conditions hold.
8. Emit lifecycle events through supported Numou contracts.

Partial executions remain visible for retry or cleanup and must never be reported as completed.

## Restore workflow
1. Resolve immutable manifest and verify authenticity/integrity.
2. Build a plan for source, target, tenant, scope, compatibility, and conflicts.
3. Authorize access to both backup scope and target scope.
4. Require approval for destructive or in-place operations according to policy.
5. Restore to isolated staging by default.
6. Run provider and application-level validation.
7. Promote/cut over only through an explicit operation.
8. Record outcome and emit lifecycle events.

## Consistency levels
- CRASH_CONSISTENT: recoverable state comparable to abrupt process/host interruption.
- APPLICATION_CONSISTENT: source-specific quiescing/export hooks establish application-level consistency.
- TRANSACTIONALLY_COORDINATED: capture is coordinated with source transaction/log mechanisms and has a documented recovery point.

Never claim distributed atomic consistency across independent services without a real coordination protocol and documented failure semantics.

## Data classification
Separate authoritative data, rebuildable data, control metadata, and secrets/keys. Rebuildable indexes and projections should normally be recreated from authoritative sources. Manifests contain references to approved key management, never credentials or plaintext keys.

## Non-goals
Replacing database-native engines; general-purpose file synchronization; owning business export/import rules; guaranteeing fixed RPO/RTO independent of deployment; replacing event sourcing, audit, HA, or replication; and pretending a distributed restore is globally atomic.
