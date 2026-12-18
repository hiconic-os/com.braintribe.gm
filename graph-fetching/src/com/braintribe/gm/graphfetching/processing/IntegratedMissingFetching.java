package com.braintribe.gm.graphfetching.processing;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import com.braintribe.common.attribute.AttributeContext;
import com.braintribe.gm.graphfetching.api.FetchParallelization;
import com.braintribe.gm.graphfetching.api.node.AbstractEntityGraphNode;
import com.braintribe.gm.graphfetching.api.node.EntityCollectionPropertyGraphNode;
import com.braintribe.gm.graphfetching.api.node.EntityGraphNode;
import com.braintribe.gm.graphfetching.api.node.EntityPropertyGraphNode;
import com.braintribe.gm.graphfetching.api.node.MapPropertyGraphNode;
import com.braintribe.gm.graphfetching.api.node.PropertyGraphNode;
import com.braintribe.gm.graphfetching.api.node.ScalarCollectionPropertyGraphNode;
import com.braintribe.gm.graphfetching.api.query.FetchJoin;
import com.braintribe.gm.graphfetching.api.query.FetchQuery;
import com.braintribe.gm.graphfetching.api.query.FetchQueryFactory;
import com.braintribe.gm.graphfetching.api.query.FetchQueryOptions;
import com.braintribe.gm.graphfetching.api.query.FetchResults;
import com.braintribe.model.generic.GenericEntity;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.LinearCollectionType;
import com.braintribe.model.generic.reflection.MapType;
import com.braintribe.model.generic.reflection.Property;
import com.braintribe.model.processing.session.api.persistence.PersistenceGmSession;
import com.braintribe.utils.collection.impl.AttributeContexts;

/**
 * One invocation-wide identity map and one breadth-first walk. A missing edge is queried only for the owners that
 * lack it; loaded and queried children rejoin the same cohort before the next level. All session access and graph
 * mutation stays on the calling thread. In particular, query results are never linked by query worker threads.
 */
final class IntegratedMissingFetching {
    private static final Object[] END_OF_BULK = new Object[0];
    private static final int QUEUED_ROWS_PER_BULK = 256;

    private static final class PendingBulk {
        final Set<Object> ids;
        final BlockingQueue<Object[]> rows = new ArrayBlockingQueue<>(QUEUED_ROWS_PER_BULK);
        Future<?> worker;

        PendingBulk(Set<Object> ids) {
            this.ids = ids;
        }
    }

    private static final class Identity {
        final EntityType<?> type;
        final Object partition;
        final Object id;

        Identity(GenericEntity entity) {
            type = entity.entityType();
            partition = entity.getPartition();
            id = entity.getId();
        }

        @Override
        public int hashCode() {
            return Objects.hash(type, partition, id);
        }

        @Override
        public boolean equals(Object other) {
            if (!(other instanceof Identity))
                return false;
            Identity that = (Identity) other;
            return type == that.type && Objects.equals(partition, that.partition) && Objects.equals(id, that.id);
        }
    }

    private static final class Task {
        final AbstractEntityGraphNode node;
        final List<GenericEntity> entities;

        Task(AbstractEntityGraphNode node, List<GenericEntity> entities) {
            this.node = node;
            this.entities = entities;
        }
    }

    private final PersistenceGmSession session;
    private final String accessId;
    private final FetchQueryFactory queryFactory;
    private final int bulkSize;
    private final int maxParallel;
    private final boolean parallelQueries;
    private final ExecutorService suppliedExecutor;
    private final boolean attached;
    private final boolean refresh;
    private final Map<Identity, GenericEntity> identities = new HashMap<>();
    private final Map<GenericEntity, Set<EntityGraphNode>> visited = new IdentityHashMap<>();
    private final Queue<Task> tasks = new ArrayDeque<>();
    private ExecutorService ownedExecutor;

    IntegratedMissingFetching(PersistenceGmSession session, FetchQueryFactory queryFactory, int bulkSize,
            int maxParallel, FetchParallelization parallelization, ExecutorService executor,
            AbstractEntityGraphNode root, Collection<? extends GenericEntity> roots, boolean refresh) {
        if (bulkSize < 1)
            throw new IllegalArgumentException("bulkSize must be positive");
        if (maxParallel < 1)
            throw new IllegalArgumentException("maxParallel must be positive");
        this.session = session;
        this.accessId = session.getAccessId();
        this.queryFactory = queryFactory;
        this.bulkSize = bulkSize;
        this.maxParallel = maxParallel;
        this.parallelQueries = parallelization.isBulkParallel() && queryFactory.supportsParallelQueries();
        this.suppliedExecutor = executor;
        this.attached = !roots.isEmpty() && roots.iterator().next().session() == session;
        this.refresh = refresh;
        List<GenericEntity> canonicalRoots = new ArrayList<>(roots.size());
        for (GenericEntity rootEntity : roots) {
            if ((rootEntity.session() == session) != attached)
                throw new IllegalArgumentException("Attached and detached roots cannot be mixed in one fetch");
            canonicalRoots.add(canonical(rootEntity));
        }
        enqueue(root, canonicalRoots);
    }

    void fetch() {
        try {
            Task task;
            while ((task = tasks.poll()) != null) {
                for (EntityGraphNode node : task.node.entityNodes()) {
                    List<GenericEntity> owners = new ArrayList<>();
                    for (GenericEntity entity : task.entities) {
                        if (!node.entityType().isAssignableFrom(entity.entityType()))
                            continue;
                        Set<EntityGraphNode> handled = visited.computeIfAbsent(entity,
                                ignored -> Collections.newSetFromMap(new IdentityHashMap<EntityGraphNode, Boolean>()));
                        if (handled.add(node))
                            owners.add(entity);
                    }
                    if (!owners.isEmpty())
                        process(node, owners);
                }
            }
        } finally {
            if (ownedExecutor != null)
                ownedExecutor.shutdownNow();
        }
    }

    private void process(EntityGraphNode node, List<GenericEntity> owners) {
        for (ScalarCollectionPropertyGraphNode propertyNode : node.scalarCollectionProperties().values())
            fill(node, propertyNode, owners);

        for (EntityPropertyGraphNode propertyNode : node.entityProperties().values()) {
            fill(node, propertyNode, owners);
            List<GenericEntity> children = new ArrayList<>();
            for (GenericEntity owner : owners) {
                Object value = propertyNode.property().get(owner);
                if (value instanceof GenericEntity)
                    children.add((GenericEntity) value);
            }
            enqueue(propertyNode.entityNode(), children);
        }

        for (EntityCollectionPropertyGraphNode propertyNode : node.entityCollectionProperties().values()) {
            fill(node, propertyNode, owners);
            List<GenericEntity> children = new ArrayList<>();
            for (GenericEntity owner : owners) {
                Collection<?> values = (Collection<?>) propertyNode.property().get(owner);
                if (values != null)
                    for (Object value : values)
                        if (value instanceof GenericEntity)
                            children.add((GenericEntity) value);
            }
            enqueue(propertyNode.entityNode(), children);
        }

        for (MapPropertyGraphNode propertyNode : node.mapProperties().values()) {
            fill(node, propertyNode, owners);
            List<GenericEntity> keys = new ArrayList<>();
            List<GenericEntity> values = new ArrayList<>();
            for (GenericEntity owner : owners) {
                Map<?, ?> entries = (Map<?, ?>) propertyNode.property().get(owner);
                if (entries == null)
                    continue;
                for (Map.Entry<?, ?> entry : entries.entrySet()) {
                    if (entry.getKey() instanceof GenericEntity)
                        keys.add((GenericEntity) entry.getKey());
                    if (entry.getValue() instanceof GenericEntity)
                        values.add((GenericEntity) entry.getValue());
                }
            }
            enqueue(propertyNode.keyNode(), keys);
            enqueue(propertyNode.valueNode(), values);
        }
    }

    private void fill(EntityGraphNode node, PropertyGraphNode propertyNode, List<GenericEntity> owners) {
        Property property = propertyNode.property();
        Map<Object, GenericEntity> missing = new LinkedHashMap<>();
        for (GenericEntity owner : owners)
            if (refresh || property.isAbsent(owner))
                missing.put(owner.getId(), owner);
        if (missing.isEmpty())
            return;

        List<Object> ids = new ArrayList<>(missing.keySet());
        List<Set<Object>> bulks = new ArrayList<>();
        for (int offset = 0; offset < ids.size(); offset += bulkSize)
            bulks.add(new HashSet<>(ids.subList(offset, Math.min(offset + bulkSize, ids.size()))));

        if (parallelQueries && bulks.size() > 1) {
            ExecutorService pool = suppliedExecutor != null ? suppliedExecutor : ownedExecutor();
            AttributeContext context = AttributeContexts.peek();
            Queue<PendingBulk> pending = new ArrayDeque<>();
            PendingBulk active = null;
            int next = 0;
            try {
                while (next < bulks.size() || !pending.isEmpty()) {
                    while (next < bulks.size() && pending.size() < maxParallel) {
                        PendingBulk bulk = new PendingBulk(bulks.get(next++));
                        bulk.worker = pool.submit(() -> AttributeContexts.with(context).run(() -> {
                            queryRows(node, property, bulk.ids, row -> putRow(bulk.rows, row));
                            putRow(bulk.rows, END_OF_BULK);
                        }));
                        pending.add(bulk);
                    }
                    try {
                        active = pending.remove();
                        Map<Object, Object> values = new HashMap<>();
                        while (true) {
                            Object[] row = active.rows.poll(100, TimeUnit.MILLISECONDS);
                            if (row == END_OF_BULK)
                                break;
                            if (row != null)
                                acceptRow(propertyNode, property, values, row);
                            else if (active.worker.isDone()) {
                                active.worker.get();
                                throw new IllegalStateException("Query worker ended without completing its bulk");
                            }
                        }
                        assignBulk(propertyNode, property, missing, active.ids, values);
                        active = null;
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new IllegalStateException("Graph fetch interrupted", e);
                    } catch (ExecutionException e) {
                        throw new IllegalStateException("Graph fetch query failed", e.getCause());
                    }
                }
            } finally {
                if (active != null)
                    active.worker.cancel(true);
                for (PendingBulk bulk : pending)
                    bulk.worker.cancel(true);
            }
        } else {
            for (Set<Object> bulk : bulks) {
                Map<Object, Object> values = new HashMap<>();
                queryRows(node, property, bulk, row -> acceptRow(propertyNode, property, values, row));
                assignBulk(propertyNode, property, missing, bulk, values);
            }
        }
    }

    private static void putRow(BlockingQueue<Object[]> rows, Object[] row) {
        try {
            rows.put(row);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Query worker interrupted", e);
        }
    }

    private void assignBulk(PropertyGraphNode propertyNode, Property property,
            Map<Object, GenericEntity> missing, Set<Object> bulk, Map<Object, Object> values) {
        for (Object id : bulk) {
            Object value = values.get(id);
            if (value == null && property.getType().isCollection())
                value = propertyNode instanceof MapPropertyGraphNode ? ((MapType) property.getType()).createPlain()
                        : ((LinearCollectionType) property.getType()).createPlain();
            // Direct hydration does not emit a user manipulation for a value supplied by persistence.
            property.setDirect(missing.get(id), value);
        }
    }

    private ExecutorService ownedExecutor() {
        if (ownedExecutor == null)
            ownedExecutor = Executors.newFixedThreadPool(maxParallel);
        return ownedExecutor;
    }

    private void queryRows(EntityGraphNode node, Property property, Set<Object> bulk, Consumer<Object[]> sink) {
        FetchQueryOptions options = new FetchQueryOptions();
        options.setHydrateAbsentEntitiesIfPossible(true);
        FetchQuery query = queryFactory.createQuery(node.entityType(), accessId, options);
        FetchJoin joined = query.from().join(property);
        joined.orderByIfRequired();
        int width = property.getType() instanceof MapType ? 3 : 2;
        try (FetchResults results = query.fetchFor(bulk)) {
            while (results.next()) {
                Object[] row = new Object[width];
                for (int i = 0; i < width; i++)
                    row[i] = results.get(i);
                sink.accept(row);
            }
        }
    }

    private void acceptRow(PropertyGraphNode propertyNode, Property property, Map<Object, Object> values,
            Object[] row) {
        Object ownerId = row[0];
        if (propertyNode instanceof MapPropertyGraphNode) {
            Map<Object, Object> map = (Map<Object, Object>) values.computeIfAbsent(ownerId,
                    ignored -> ((MapType) property.getType()).createPlain());
            map.put(canonicalValue(row[1]), canonicalValue(row[2]));
        } else if (property.getType().isCollection()) {
            Collection<Object> collection = (Collection<Object>) values.computeIfAbsent(ownerId,
                    ignored -> ((LinearCollectionType) property.getType()).createPlain());
            collection.add(canonicalValue(row[1]));
        } else {
            values.put(ownerId, canonicalValue(row[1]));
        }
    }

    private Object canonicalValue(Object value) {
        return value instanceof GenericEntity ? canonical((GenericEntity) value) : value;
    }

    private GenericEntity canonical(GenericEntity entity) {
        if (entity == null || entity.getId() == null)
            return entity;
        Identity key = new Identity(entity);
        GenericEntity existing = identities.get(key);
        if (existing != null)
            return existing;
        if (attached) {
            GenericEntity inSession = session.getEntitiesView().findEntity(entity.reference());
            if (inSession != null)
                entity = inSession;
            else if (entity.session() != session)
                entity = session.merge().adoptUnexposed(true).suspendHistory(true).doFor(entity);
        }
        identities.put(key, entity);
        return entity;
    }

    private void enqueue(AbstractEntityGraphNode node, List<GenericEntity> entities) {
        if (node != null && !entities.isEmpty() && node.hasCollectionOrEntityProperties())
            tasks.add(new Task(node, entities));
    }
}
