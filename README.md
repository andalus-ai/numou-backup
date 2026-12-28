# Numou Backup

Numou Backup is the ecosystem capability for backup orchestration, recovery, verification, replication, and data portability across Numou deployments.

**Status: executable foundation in progress.** The repository contains framework-neutral domain and provider contracts plus a versioned JSON manifest codec. It does not yet provide a runnable backup service or production storage/database adapters.

## Modules
- `backup-domain`: backup plans, execution lifecycle, artifact and manifest invariants, guarded restore planning. No runtime or vendor SDK dependency.
- `backup-application`: backup submission use case and a single atomic persistence boundary for idempotency reservation, execution creation, and outbox publication intent.
- `backup-spi`: provider-neutral source/destination contracts and durable idempotency-store contract (atomic claims, leases, and fencing).
- `backup-serialization`: versioned JSON manifest codec, kept outside the domain model.
- `backup-store-postgresql`: PostgreSQL implementation of durable idempotency claims, leases, fencing, and replay. Apply its versioned SQL migration before use.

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
- `AGENTS.md`
- `docs/architecture/OVERVIEW.md`
- `docs/architecture/PROVIDER-CONTRACTS.md`
- `docs/architecture/RECOVERY-AND-SAFETY.md`
- `docs/ROADMAP.md`

Build and test with the Maven wrapper or Maven after installing the shared `numou-parent` from `andalus-ai/numu`, as configured in CI.
