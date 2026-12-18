# Integrated graph fetching

## Current implementation

`FetchBuilderImpl` routes `fetch`, `fetchDetached`, and `fetchMissing` through one flat, breadth-first walker. Refresh
queries every requested association and collection; missing fetches query only absent owners. A shallow clone is made
only for the distinct root objects returned by `fetchDetached`. No final graph merge takes place.

The coordinator on the calling thread owns the invocation identity map, checks the session identity cache whenever
a result entity appears, registers newly hydrated entities with history suspended, and links properties. A session
manifestation can still be announced when a new entity becomes visible; hydration emits no property change event.
It also combines already-loaded and newly queried children before walking deeper. A failed bulk leaves that bulk absent
and a later `fetchMissing` can resume; previously completed bulks stay hydrated.

The Hibernate factory explicitly opts into concurrent detached queries. The walker limits outstanding bulks to
`maxParallel`, hands rows over through a 256-row queue per bulk, and applies them serially. The generic
GM-session factory remains serial because its queries use one session. Legacy join-tuning builder methods remain for
source compatibility but have no effect on the flat walker.

Scalar fields are hydrated with their entity query; scalar collections remain explicit graph edges. Translating
`TraversingCriterion` to graph nodes and integrating the walker into `IncrementalAccess` are separate follow-up work.

## Invariants

* A fetch invocation has one identity registry. A persistent identity includes its concrete type, partition, and id; subtype and base-type lookups must resolve to the same entry.
* Only the coordinator thread reads or mutates a managed session, including its identity cache, entities, collections, and manipulation signalling.
* Query workers may run in parallel but return detached rows. They never link a result to an input entity or register it in the session.
* One `(entity identity, property)` has one in-flight load. A loaded `null` or empty collection counts as present.
* The next graph node receives one combined cohort from loaded and fetched edges. Missing affects the current query's owner set, not the subsequent walk's grouping.
* A failed query cannot mark its property loaded. Earlier completed batches may remain loaded; a later `fetchMissing` can resume.

## Coordinator loop

1. Resolve each encountered entity against the invocation registry and, for attached output, the session's identity cache. This is repeated as query results discover new identities; an initial scan alone is insufficient.
2. For every graph node and property, collect owners into one cohort. For reuse, inspect absence without triggering lazy loading. Register values of loaded edges and hold their children in the cohort. Group missing owners into query bulks.
3. Execute bulks through `FetchQueryFactory` with bounded parallelism and bounded result hand-off. Decode each row on the query worker but do not touch the target graph.
4. On the coordinator, reconcile every result identity. Adopt new scalar-filled entities into the session or detached registry, preserving values already loaded or locally modified on existing entities. Assign edges and collections serially using hydration semantics that match today's history suspension.
5. After all bulks for the property cohort finish, unite loaded and fetched children, deduplicate by identity, and submit them together to the next node. Different properties and owner bulks may execute in parallel, but their downstream cohorts must be coalesced before dispatch.

## Backends and contracts

`GmSessionFetchQueryFactory` and Hibernate's SQL factory must satisfy the same query result contract. Hibernate already takes an independent JDBC connection per query. Concurrent `queryDetached()` calls on one GM session need a specific safety test or independent query contexts.

The public operations remain `fetch` (refresh), `fetchMissing` (reuse), and `fetchDetached` (new detached output). Session versus detached target is independent of refresh versus reuse. Join tuning can be retired after the flat engine passes parity and performance checks.

## Tests and measurements

Run the same behavioral suite against generic and Hibernate query factories. Cover shared identities over two paths, a session entity discovered only from a query result, partial owner cohorts, loaded null/empty collections, maps, list ordering, subtype aliases, cycles, local changes, manipulation history/events, partial failure and retry, and parallel bulk completion in a different order from submission. Record query count, skipped edges, rows, coordinator time, queue high-water mark, and allocation versus the old flat path.
