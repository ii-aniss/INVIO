---
sessionId: session-261204-010706-w539
---

# Requirements

### Goal
Implement the approved dedicated delivery/exit persistence model, transactional document workflows, and movement-derived stock engine; connect the existing MVC screens without redesigning the approved frontend.

### Scope
- Implement dedicated document/movement entities, repositories, constraints, and transactional migration from the shared document model.
- Provide draft creation/editing, line management, validation/cancellation, stock calculation, and existing-route integration.
- Verify movement provenance, exact statuses, atomic validation, and all seven business rules.

### Acceptance Criteria
- Statuses are exactly `BROUILLON`, `VALIDÉ`, and `ANNULÉ`.
- Each successful validation writes one movement per line, with exactly one matching source-document FK.
- Repeated-product exit quantities are aggregated before stock checks; insufficient stock leaves status, stock, and movement history unchanged.
- The stock-engine tests pass before route integration, and the complete Maven suite passes.

# Technical Design

### Current Implementation
`Document` is the shared BL/BS header (`type` discriminator) and owns `LigneDocument` through `cascade = ALL` and `orphanRemoval = true`. `Mouvement` references one `Document` and one `Produit`; `DocumentService` creates movements during transactional validation. Both document controllers, `DocumentService`, `StockService`, the dashboard, and repositories depend on these shared classes. Current status enum values are `BROUILLON`, `VALIDE`, and `ANNULE`. The existing validation loop skips subsequent lines for a product already encountered, so repeated-product exit lines can bypass the aggregate stock check.

### Proposed Class Diagram
```mermaid
graph LR
F[Fournisseur] -->|0..*| BL[BonLivraison]
BL -->|owns 1..*| LBL[LigneBonLivraison]
LBL -->|references 1| P[Produit]
S[ServiceBeneficiaire] -->|0..*| BS[BonSortie]
BS -->|owns 1..*| LBS[LigneBonSortie]
LBS -->|references 1| P
BL -->|0..*| M[MouvementStock]
BS -->|0..*| M
P -->|0..*| M
```
Each `MouvementStock` must reference exactly one source header: either `BonLivraison` or `BonSortie`, never both or neither.

### Entities and Relationships
- `BonLivraison`: identifier, reference/number, date, status, optional comment, required `Fournisseur`, and owned delivery lines.
- `LigneBonLivraison`: identifier, required parent `BonLivraison`, required `Produit`, positive quantity, and nonnegative unit price.
- `BonSortie`: identifier, reference/number, date, status, optional comment, required `ServiceBeneficiaire`, and owned exit lines.
- `LigneBonSortie`: identifier, required parent `BonSortie`, required `Produit`, and positive quantity.
- `MouvementStock`: identifier, timestamp, `TypeMouvement` (`ENTREE`/`SORTIE`), positive quantity, required `Produit`, and exactly one source FK to `BonLivraison` or `BonSortie`. The movement type must match its source: delivery → `ENTREE`, exit → `SORTIE`.
- Supplier and beneficiary service each relate one-to-many to their corresponding document type; a product relates one-to-many to document lines and movements.

### Ownership and Referential Integrity
- The two header-to-lines relationships own line lifecycle: use `cascade = ALL` and `orphanRemoval = true`, allowing draft line replacement/removal while preventing detached orphan rows. Keep both sides of each bidirectional association synchronized.
- Do not cascade from a line to its `Produit`, from a header to its `Fournisseur`/`ServiceBeneficiaire`, or from `MouvementStock` to its product/source document.
- Store the movement source using two nullable foreign keys plus a database check constraint requiring exactly one FK to be non-null. This retains real referential integrity; do not use an unvalidated generic type-and-id pair.
- Do not cascade document deletion to movements. Foreign keys and service rules must prevent deletion of any source document or product/service/supplier still referenced by persisted records. Only draft documents may be edited or removed; validated and cancelled documents are terminal.

### Status and Lifecycle
Persist the exact values `BROUILLON`, `VALIDÉ`, and `ANNULÉ` as string enum values. Allowed transitions are `BROUILLON → VALIDÉ` and `BROUILLON → ANNULÉ`; validation of a non-draft or cancelled document is rejected. Existing stored `VALIDE` and `ANNULE` values require an explicit migration/mapping before switching persisted values; no schema or data migration is part of this design-only phase.

### Movement Provenance Constraint
`MouvementStock` has a non-null `Produit` FK and positive quantity, plus nullable `bon_livraison_id` and `bon_sortie_id` FKs. Enforce source exclusivity and type/source consistency together with a database check equivalent to `(bon_livraison_id IS NOT NULL AND bon_sortie_id IS NULL AND type = 'ENTREE') OR (bon_livraison_id IS NULL AND bon_sortie_id IS NOT NULL AND type = 'SORTIE')`. Both source columns remain real foreign keys; movement rows are immutable history and are not cascaded from either header. The product and source associations do not cascade persistence or removal.

### Transactional Validation and Concurrency
Validation runs as one transaction:

1. Acquire a pessimistic write lock on the source document, then re-check that its status is `BROUILLON`, it has at least one line, and every line is valid. Draft edits and cancellation use the same document lock and re-check the draft status.
2. For exits, aggregate all line quantities by product. Lock every affected product row in ascending product-ID order, then query movement-derived stock after those locks are held. Every stock-changing validation (delivery or exit) follows the same product-locking discipline and uses an isolation level that observes committed movements after lock acquisition.
3. If any aggregate exit quantity exceeds stock, fail before inserting any movements. Otherwise persist one movement per document line (`ENTREE` for each delivery line, `SORTIE` for each exit line), then set the document status to `VALIDÉ` before commit. Any failure rolls back both movements and status.
4. The source-document lock serializes repeated/concurrent validation attempts; the second attempt re-reads the status and rejects the now non-draft document. Product locks serialize competing stock validations and prevent concurrent exits from both passing against the same available quantity. Sorting product locks gives a consistent lock order and reduces deadlock risk.

Current stock remains derived as `SUM(ENTREE) - SUM(SORTIE)`; do not maintain a separately mutable stock balance.

### Seven-Rule Verification
1. Each delivery/exit is represented by a header with owned detail lines; locked validation requires at least one line.
2. Each document can contain multiple products; repeated product lines remain representable and must not be silently skipped.
3. Stock movements are created only when draft validation succeeds, in the same transaction as the status change; source-document locking prevents duplicate effects from concurrent or repeated validation.
4. A cancelled draft has no movements and cannot be validated; validated documents cannot be cancelled without a separate approved stock-reversal workflow.
5. Every movement has a required product and exactly one FK to its originating document, guaranteed by the source/type check and real FKs.
6. Before exit movements are written, aggregate requested quantities across all lines by product, lock affected products, and compare each aggregate with available movement-derived stock; only after every product passes should one `SORTIE` movement per line be persisted. Product locks prevent concurrent overselling; roll back the complete transaction on failure. Deliveries similarly persist one `ENTREE` per line after validation.
7. Required FKs, the source/type check, and correct BL/BS supplier/service association preserve relationships. Block deletion of referenced records; do not cascade deletion to movement history.

### Compatibility Impact
The implementation adds `BonLivraison`, `LigneBonLivraison`, `BonSortie`, `LigneBonSortie`, and `MouvementStock` while retaining the legacy shared entities for compatibility. `DocumentModelMigration` copies existing headers and lines, re-homes movements to real delivery/exit FKs while preserving product, quantity, type, and timestamp, and maps `VALIDE` → `VALIDÉ` and `ANNULE` → `ANNULÉ`. The document, stock, and dashboard controllers/readers now use the dedicated services; the legacy `DocumentService` and unused legacy dashboard template remain for compatibility and are not used by the active routes.

# Delivery Steps

### ✓ Step 1: Define dedicated document aggregates and line ownership
The design specifies separate delivery and exit headers with their owned detail-line relationships.

- Define the fields and required associations for `BonLivraison`, `LigneBonLivraison`, `BonSortie`, and `LigneBonSortie`.
- Record line lifecycle ownership, `cascade = ALL`/`orphanRemoval = true`, and non-cascading product/header references.
- Include the class diagram and exact status lifecycle for approval; do not create or edit source files.

### ✓ Step 2: Specify movement provenance and verify business invariants
The design specifies a traceable movement source and demonstrates how the model satisfies all seven business rules.

- Define `MouvementStock` with required product association and exactly one source-header FK, enforced by a database check constraint.
- Map transactional validation, cancellation behavior, duplicate-line aggregation, per-line movement creation, and referenced-record deletion safeguards to the assignment rules.
- Document the existing shared-model and persisted-status migration impacts without implementing them.

### ✓ Step 3: Implement dedicated persistence and legacy-data compatibility
Implement the approved delivery/exit persistence model without discarding existing persisted documents or movements.

- Add dedicated delivery/exit headers, line entities, movement entity, and repositories with the approved FKs, ownership, statuses, and source/type integrity constraints.
- Preserve and explicitly migrate existing shared document, line, movement, and status data into the dedicated model.

### ✓ Step 4: Implement transactional document and stock services
Build the document lifecycle and movement-derived stock engine on the dedicated persistence model.

- Add `BonLivraisonService`, `BonSortieService`, `StockService`, and French business exceptions for draft lifecycle, line management, validation, cancellation, and stock queries.
- Lock documents and affected products in a deterministic order; aggregate repeated exit-product quantities before writing one movement per line.
- Ensure status changes and movements are atomic, repeated validation is rejected without duplicate effects, and failures roll back completely.

### ✓ Step 5: Verify stock-engine rules before integration
Add and pass focused tests for the document lifecycle, movement traceability, stock calculations, and rollback behavior before proceeding to route integration.

- Cover delivery and exit movements, repeated-product aggregation, insufficient stock, cancellation, draft-only editing, duplicate validation, and transaction rollback.
- Run focused stock-engine tests; do not begin route integration unless these tests pass.

### ✓ Step 6: Integrate existing routes and stock readers
Connect existing document and stock screens to the new services while preserving the approved frontend.

- Adapt document controllers and stock/dashboard readers to dedicated entities and movement provenance; retain existing routes and presentation where feasible.
- Ensure only drafts can be edited and cancelled documents never affect stock, then run the relevant existing tests and full Maven suite.