# Provider and Execution Contracts

This document describes intended contracts, not implemented Java APIs.

## Provider roles
- Source provider: discovers and captures data.
- Destination provider: stores, reads, verifies, and deletes eligible artifacts.
- Key provider: resolves key references and performs approved cryptographic operations.
- Application export provider: invokes a source capability's documented export/import contract.

Roles remain distinct even if one adapter implements multiple roles.

## Capability declaration
Providers declare implementation/version, supported source and destination kinds, capture modes, consistency levels, quiesce requirements, restore modes, streaming/resume/range-read support, checksum behavior, encryption requirements, operational limits, idempotency, cancellation, and cleanup semantics.

Unsupported capabilities are explicit. The orchestrator never infers PITR, incremental, or consistent-snapshot support from a provider name.

## Source capture request and result
A request carries operation and idempotency IDs, trusted tenant/source identity, scope, required consistency, optional recovery point/snapshot token, typed versioned provider options, and deadline/cancellation context.

A result describes artifact streams/references, capture timestamps, source identity/version, actual consistency achieved, parent artifact for incremental lineage, and verification metadata. A source receives no unrestricted access to unrelated tenants.

## Destination contract
Support begin/write/finalize or equivalent atomic publication, read/range-read, metadata/checksum inspection, conditional creation, idempotent retries, resumable multipart transfer where available, and immutable retention where supported.

Do not finalize catalog state until the destination confirms durable completion under its declared semantics.

## Manifest
A versioned, integrity-protected manifest includes stable backup ID, schema version, creation and source capture time/range, source/capability/tenant/data-scope identifiers, provider implementation versions, consistency and capture strategy, artifact IDs/sizes/media types/checksums, encryption metadata references, incremental parent dependencies, restore compatibility requirements, verification status, and provenance.

Never include credentials, plaintext keys, or sensitive configuration values. Avoid copying business payloads into catalog metadata.

## Lifecycle and idempotency
Backup execution may progress through REQUESTED, VALIDATING, CAPTURING, TRANSFERRING, VERIFYING, COMPLETED. Exceptional terminal states include FAILED, CANCELLED, PARTIAL, and EXPIRED. Restore has a separate lifecycle.

External retries use stable idempotency keys scoped to authenticated caller and operation. Replays return the existing result or a safe conflict; they must not duplicate artifacts or repeat destructive restore steps.

## Incremental lineage
Incremental/differential lineage is provider-defined and recorded explicitly. Retention cannot delete a base artifact while retained children depend on it unless the chain is consolidated or re-based safely. Restore preflight validates the complete chain and fails closed on missing, corrupt, incompatible, or unverifiable parents.
