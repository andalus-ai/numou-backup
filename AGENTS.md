# Numou Backup — Contributor Guidelines

## Before changing code
1. Read README and relevant architecture documents.
2. Inspect the actual source tree, Maven reactor, dependency versions, and tests before adding build assumptions.
3. Prefer existing Numou Foundation contracts and ecosystem services; verify their current APIs before depending on them.
4. Make one coherent, testable change at a time.

## Ownership
- Numou Backup owns backup orchestration, catalog metadata, policy evaluation, restore coordination, verification, and backup lifecycle.
- Source capabilities remain authoritative for business data, invariants, and application-aware export/import.
- Database, storage, and key-management vendors are accessed through adapters.
- Integrate with existing Numou identity, tenant, authorization, event, notification, and audit contracts. Do not duplicate those services.
- A backup manifest is provenance and recovery metadata, not a second business database.

## Reliability and security
- Carry operation ID, correlation context, initiator identity, and explicit scope on every operation.
- Derive tenant scope from trusted execution context and revalidate authorization at execution boundaries.
- Declare whether capture is crash-consistent, application-consistent, or transactionally coordinated.
- Restore requires preflight, target identity checks, conflict/overwrite policy, and audit.
- Default restore to isolated staging. Production replacement requires explicit elevated authorization and approval policy.
- Never log credentials, encryption keys, provider secrets, or sensitive backup contents.
- Backup and retention must never delete source data.
- Retention must respect legal holds, immutability, replication state, and incremental dependencies.
- Do not claim recoverability until restore verification succeeds.

## Contracts and testing
- Keep domain contracts framework- and provider-neutral.
- Version manifests and public contracts; reject unsupported versions safely.
- Providers declare capabilities and consistency guarantees explicitly.
- Make retried commands idempotent; distinguish retryable, terminal, and ambiguous outcomes.
- Test domain invariants without infrastructure, adapters against provider semantics, and restore in isolated targets.
- Test tenant isolation and authorization denial paths.
- Report exact test commands/results; never claim unverified builds or restore drills.

## Documentation
Keep this file concise. Put architecture decisions, provider contracts, threat assumptions, and runbooks in docs/.
