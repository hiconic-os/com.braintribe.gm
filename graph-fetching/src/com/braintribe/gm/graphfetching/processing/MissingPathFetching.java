package com.braintribe.gm.graphfetching.processing;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.function.BiConsumer;

import com.braintribe.gm.graphfetching.api.Fetching;
import com.braintribe.gm.graphfetching.api.node.AbstractEntityGraphNode;
import com.braintribe.gm.graphfetching.api.node.EntityCollectionPropertyGraphNode;
import com.braintribe.gm.graphfetching.api.node.EntityGraphNode;
import com.braintribe.gm.graphfetching.api.node.EntityPropertyGraphNode;
import com.braintribe.gm.graphfetching.api.node.MapPropertyGraphNode;
import com.braintribe.gm.graphfetching.api.node.PropertyGraphNode;
import com.braintribe.gm.graphfetching.api.node.ScalarCollectionPropertyGraphNode;
import com.braintribe.model.generic.GenericEntity;
import com.braintribe.model.generic.reflection.Property;

/**
 * Traverses the materialized part of a graph without resolving absent properties. Missing edges are fetched in batches,
 * one property at a time, before traversal continues below them. The visited set belongs to this invocation only: a later
 * invocation inspects the session's current absence information again.
 */
final class MissingPathFetching {
	private static class Task {
		final AbstractEntityGraphNode node;
		final Collection<? extends GenericEntity> entities;

		Task(AbstractEntityGraphNode node, Collection<? extends GenericEntity> entities) {
			this.node = node;
			this.entities = entities;
		}
	}

	private final Queue<Task> tasks = new ArrayDeque<>();
	private final Map<GenericEntity, Set<EntityGraphNode>> visited = new IdentityHashMap<>();
	private final BiConsumer<AbstractEntityGraphNode, Collection<? extends GenericEntity>> shallowFetcher;

	MissingPathFetching(AbstractEntityGraphNode root, Collection<? extends GenericEntity> entities,
			BiConsumer<AbstractEntityGraphNode, Collection<? extends GenericEntity>> shallowFetcher) {
		this.shallowFetcher = shallowFetcher;
		enqueue(root, entities);
	}

	void fetch() {
		Task task;
		while ((task = tasks.poll()) != null) {
			for (EntityGraphNode node : task.node.entityNodes()) {
				List<GenericEntity> eligible = new ArrayList<>();
				for (GenericEntity entity : task.entities) {
					if (entity == null || !node.entityType().isAssignableFrom(entity.entityType()))
						continue;
					Set<EntityGraphNode> handled = visited.computeIfAbsent(entity,
							ignored -> Collections.newSetFromMap(new IdentityHashMap<EntityGraphNode, Boolean>()));
					if (handled.add(node))
						eligible.add(entity);
				}
				if (!eligible.isEmpty())
					process(node, eligible);
			}
		}
	}

	private void process(EntityGraphNode node, List<GenericEntity> entities) {
		for (ScalarCollectionPropertyGraphNode propertyNode : node.scalarCollectionProperties().values())
			fetchAbsent(node, propertyNode, entities);

		for (EntityPropertyGraphNode propertyNode : node.entityProperties().values()) {
			fetchAbsent(node, propertyNode, entities);
			if (propertyNode.entityNode() != null) {
				List<GenericEntity> children = new ArrayList<>();
				for (GenericEntity entity : entities) {
					if (propertyNode.property().isAbsent(entity))
						continue;
					GenericEntity child = (GenericEntity) propertyNode.property().get(entity);
					if (child != null)
						children.add(child);
				}
				enqueue(propertyNode.entityNode(), children);
			}
		}

		for (EntityCollectionPropertyGraphNode propertyNode : node.entityCollectionProperties().values()) {
			fetchAbsent(node, propertyNode, entities);
			if (propertyNode.entityNode() != null) {
				List<GenericEntity> children = new ArrayList<>();
				for (GenericEntity entity : entities) {
					if (propertyNode.property().isAbsent(entity))
						continue;
					Collection<?> values = (Collection<?>) propertyNode.property().get(entity);
					if (values != null)
						for (Object value : values)
							if (value instanceof GenericEntity)
								children.add((GenericEntity) value);
				}
				enqueue(propertyNode.entityNode(), children);
			}
		}

		for (MapPropertyGraphNode propertyNode : node.mapProperties().values()) {
			fetchAbsent(node, propertyNode, entities);
			List<GenericEntity> keys = new ArrayList<>();
			List<GenericEntity> values = new ArrayList<>();
			for (GenericEntity entity : entities) {
				if (propertyNode.property().isAbsent(entity))
					continue;
				Map<?, ?> entries = (Map<?, ?>) propertyNode.property().get(entity);
				if (entries != null)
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

	private void fetchAbsent(EntityGraphNode node, PropertyGraphNode propertyNode, List<GenericEntity> entities) {
		Property property = propertyNode.property();
		List<GenericEntity> missing = new ArrayList<>();
		for (GenericEntity entity : entities)
			if (property.isAbsent(entity))
				missing.add(entity);

		if (!missing.isEmpty())
			shallowFetcher.accept(Fetching.rootNode(node.entityType(), Fetching.node(property.getName())), missing);
	}

	private void enqueue(AbstractEntityGraphNode node, Collection<? extends GenericEntity> entities) {
		if (node != null && !entities.isEmpty() && node.hasCollectionOrEntityProperties())
			tasks.add(new Task(node, entities));
	}
}
