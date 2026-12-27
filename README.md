# Numou Backup

Numou Backup is the ecosystem capability for backup orchestration, recovery, verification, replication, and data portability across Numou deployments.

**Status: architecture foundation.** This repository is currently empty of executable backup functionality; these documents establish ownership and implementation direction.

## Scope
- Backup plans, executions, artifacts, manifests, and catalog
- Pluggable source and destination providers
- Full and incremental workflows where providers support them
- Restore planning, guarded execution, and verification
- Tenant-scoped backup and restore
- Retention, encryption integration, integrity checks, replication, and recovery drills

## Ownership
Numou Backup owns orchestration, catalog metadata, policy evaluation, restore coordination, and verification workflows. Source services remain authoritative for business data and application-aware export/import semantics. Provider SDKs belong in adapters, never in domain contracts.

## Design principles
1. A successful upload is not proof of recoverability.
2. Provider capabilities and consistency guarantees must be explicit.
3. Tenant identifiers are not authorization.
4. Restore defaults to isolated staging; production overwrite requires explicit safeguards.
5. Manifests are versioned and portable; secrets and plaintext keys never belong in them.
6. Backup storage credentials are isolated from production credentials.
7. Rebuildable indexes and caches should generally be rebuilt from authoritative data.

## Start here
- docs/architecture/OVERVIEW.md
- docs/architecture/PROVIDER-CONTRACTS.md
- docs/architecture/RECOVERY-AND-SAFETY.md
- docs/ROADMAP.md

Read AGENTS.md before contributing. The intended runtime direction is Java with Quarkus 4.x, subject to verifying current Numou build conventions before adding a Maven reactor.
