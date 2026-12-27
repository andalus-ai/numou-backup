# Recovery and Safety Model

## Restore is privileged
Backup creation is generally additive; restore can overwrite or expose data. Treat it as a high-impact operation. Default to isolated staging. In-place production restore requires target identity verification, elevated authorization, configured approval, conflict strategy, and durable audit.

## Restore plan
Before execution, produce an inspectable plan containing backup/manifest version, tenant and source scope, target environment/tenant/resource identity, compatibility and provider requirements, artifact dependency chain and integrity, expected impact, conflict policy, resource estimates where available, approvals, and cutover steps.

Bind approval to the exact manifest and target identity. Any material change invalidates prior approval.

## Tenant safety
Tenant scope comes from trusted execution context. Authorization covers both reading the backup and writing to the target. Cross-tenant restore is denied by default. Cross-tenant migration is a separate audited workflow with explicit mapping and validation. A tenant ID is never proof of authorization. Workers use scoped, expiring grants and revalidate at execution time.

## Integrity and encryption
Verify cryptographic checksums for every artifact and authenticate manifests. Document trust roots and signing-key rotation/revocation before production use. Production data must be encrypted in transit and at rest. Keys are managed outside backup artifacts and the production database; recovery procedures include independent recovery of key management.

## RPO and RTO
RPO/RTO are policy targets, not platform guarantees. Reports distinguish configured targets, measured drill performance, and actual recovery points.

## Verification levels
- Artifact verification: expected size and checksum match.
- Manifest verification: schema, authenticity, lineage, and references are valid.
- Restore verification: artifact restores to an isolated target.
- Application verification: owning capability validates domain invariants and readiness.

Expose exactly which levels passed. Checksum-only validation is not a successful restore test.

## Retention and control-plane recovery
Retention considers legal hold, immutable storage, incremental dependencies, replication completion, and policy version. Deletion is privileged, previewable, and auditable.

Document recovery of the backup control plane itself: catalog database, manifest trust, key references, provider configuration, and worker registration. Keep at least one recovery path independent of the primary production environment and credentials.
