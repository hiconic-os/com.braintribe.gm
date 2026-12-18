package com.braintribe.gm.graphfetching.api;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.ExecutorService;

import com.braintribe.gm.graphfetching.api.query.FetchQueryFactory;
import com.braintribe.model.generic.GenericEntity;

public interface FetchBuilder {
	FetchBuilder queryFactory(FetchQueryFactory queryFactory);
	FetchBuilder executor(ExecutorService executor);
	FetchBuilder bulkSize(int bulkSize);
	FetchBuilder toOneJoinThreshold(int toOneJoinThreshold);
	FetchBuilder toOneScalarThreshold(int threshold);
	FetchBuilder joinProbabilityThreshold(double threshold);
	FetchBuilder joinProbabilityDefault(double probability);
	FetchBuilder maxParallel(int maxParallel);
	FetchBuilder parallelization(FetchParallelization parallelization);
	FetchBuilder polymorphicJoin(boolean polymorphicJoin);
	
	<E extends GenericEntity> List<E> fetchDetached(Collection<? extends E> entities);
	
	void fetch(Collection<? extends GenericEntity> entities);

	/**
	 * Completes the requested graph on the supplied entities without querying associations and collections that are already
	 * materialized. Loaded values are treated as the current session state, including local changes. Use {@link #fetch(Collection)}
	 * when the graph must be refreshed from persistence instead.
	 */
	void fetchMissing(Collection<? extends GenericEntity> entities);
}
