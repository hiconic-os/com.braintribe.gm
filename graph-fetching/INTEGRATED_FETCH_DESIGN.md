# Integrated graph fetching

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
