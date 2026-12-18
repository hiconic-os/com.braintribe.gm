package com.braintribe.gm.graphfetching.processing;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.ExecutorService;

import com.braintribe.gm.graphfetching.api.FetchBuilder;
import com.braintribe.gm.graphfetching.api.FetchParallelization;
import com.braintribe.gm.graphfetching.api.node.AbstractEntityGraphNode;
import com.braintribe.gm.graphfetching.api.query.FetchQueryFactory;
import com.braintribe.gm.graphfetching.processing.query.GmSessionFetchQueryFactory;
import com.braintribe.gm.graphfetching.processing.util.FetchingTools;
import com.braintribe.model.generic.GenericEntity;
import com.braintribe.model.processing.session.api.persistence.PersistenceGmSession;

public class FetchBuilderImpl implements FetchBuilder {
	private PersistenceGmSession session;
	private AbstractEntityGraphNode node;
	private FetchQueryFactory queryFactory;
	private ExecutorService executor;
	private int bulkSize = 100;
	private int maxParallel = 10;
	private FetchParallelization parallelization = FetchParallelization.FETCH_AND_BULK;

	public FetchBuilderImpl(PersistenceGmSession session, AbstractEntityGraphNode node) {
		super();
		this.session = session;
		this.node = node;
	}

	@Override
	public FetchBuilder queryFactory(FetchQueryFactory queryFactory) {
		this.queryFactory = queryFactory;
		return this;
	}

	@Override
	public FetchBuilder bulkSize(int bulkSize) {
		this.bulkSize = bulkSize;
		return this;
	}

	@Override
	public FetchBuilder toOneScalarThreshold(int threshold) {
		return this;
	}

	@Override
	public FetchBuilder toOneJoinThreshold(int toOneJoinThreshold) {
		return this;
	}

	@Override
	public FetchBuilder joinProbabilityDefault(double probability) {
		return this;
	}

	@Override
	public FetchBuilder joinProbabilityThreshold(double threshold) {
		return this;
	}

	@Override
	public FetchBuilder maxParallel(int maxParallel) {
		this.maxParallel = maxParallel;
		return this;
	}

	@Override
	public FetchBuilder parallelization(FetchParallelization parallelization) {
		this.parallelization = parallelization;
		return this;
	}

	@Override
	public FetchBuilder polymorphicJoin(boolean polymorphicJoin) {
		return this;
	}

	@Override
	public FetchBuilder executor(ExecutorService executor) {
		this.executor = executor;
		return this;
	}

	@Override
	public <E extends GenericEntity> List<E> fetchDetached(Collection<? extends E> entities) {
		List<E> detachedEntities = new ArrayList<>();

		for (E entity : entities) {
			E detachedEntity = FetchingTools.cloneDetachment(entity);
			detachedEntities.add(detachedEntity);
		}

		integrated(detachedEntities, true);
		return detachedEntities;
	}

	@Override
	public void fetch(Collection<? extends GenericEntity> entities) {
		integrated(entities, true);
	}

	@Override
	public void fetchMissing(Collection<? extends GenericEntity> entities) {
		integrated(entities, false);
	}

	private void integrated(Collection<? extends GenericEntity> entities, boolean refresh) {
		if (entities.isEmpty())
			return;
		FetchQueryFactory factory = queryFactory != null ? queryFactory : new GmSessionFetchQueryFactory(session);
		new IntegratedMissingFetching(session, factory, bulkSize, maxParallel, parallelization, executor,
				node, entities, refresh).fetch();
	}

	@Override
	public String toString() {
		return "FetchBuilderImpl [mode=flat, bs=" + bulkSize + ", mp=" + maxParallel
				+ ", parallel=" + parallelization + "]";
	}

}
