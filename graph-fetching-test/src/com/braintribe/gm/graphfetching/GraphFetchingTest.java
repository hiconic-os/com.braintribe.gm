package com.braintribe.gm.graphfetching;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.Test;

import com.braintribe.gm.graphfetching.api.Fetching;
import com.braintribe.gm.graphfetching.api.node.EntityGraphNode;
import com.braintribe.gm.graphfetching.api.query.FetchQuery;
import com.braintribe.gm.graphfetching.api.query.FetchQueryFactory;
import com.braintribe.gm.graphfetching.api.query.FetchQueryOptions;
import com.braintribe.gm.graphfetching.api.query.FetchResults;
import com.braintribe.gm.graphfetching.processing.query.GmSessionFetchQueryFactory;
import com.braintribe.gm.graphfetching.test.model.Address;
import com.braintribe.gm.graphfetching.test.model.Company;
import com.braintribe.gm.graphfetching.test.model.Person;
import com.braintribe.model.access.IncrementalAccess;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.processing.session.api.persistence.PersistenceGmSession;
import com.braintribe.testing.tools.gm.GmTestTools;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class GraphFetchingTest extends AbstractGraphFetchingTest {

	@Override
	protected boolean generateIds() {
		return true;
	}

	@Override
	protected IncrementalAccess buildAccess() {
		return GmTestTools.newSmoodAccessMemoryOnly(ACCESS_ID_TEST, model);
	}

	@Override
	public void testPolymorphism() {
		super.testPolymorphism();
	}

	@Test
	public void fetchMissingReusesLoadedPrefixAcrossCalls() {
		Company stored = lazySeeder.get().getCompanies().get(0);
		PersistenceGmSession session = newSession();
		Company company = session.query().entity(Company.T, stored.getId()).require();

		EntityGraphNode addressOnly = Fetching.rootNode(Company.T, Fetching.node(Company.address));
		Fetching.fetch(session, addressOnly, Collections.singleton(company));
		assertFalse(Company.T.getProperty(Company.address).isAbsent(company));
		assertTrue(Address.T.getProperty(Address.city).isAbsent(company.getAddress()));

		AtomicInteger queries = new AtomicInteger();
		FetchQueryFactory countingFactory = countingFactory(session, queries);
		EntityGraphNode deeper = Fetching.rootNode(Company.T,
				Fetching.node(Company.address, Fetching.node(Address.city)));
		Fetching.build(session, deeper).queryFactory(countingFactory).fetchMissing(Collections.singleton(company));

		assertEquals("Only the missing city edge should require a query", 1, queries.get());
		assertNotNull(company.getAddress().getCity());
		assertFalse(Address.T.getProperty(Address.city).isAbsent(company.getAddress()));

		Fetching.build(session, deeper).queryFactory(countingFactory).fetchMissing(Collections.singleton(company));
		assertEquals("The second use case must reuse the completed graph", 1, queries.get());
	}

	@Test
	public void fetchMissingContinuesThroughLoadedCollection() {
		Company stored = lazySeeder.get().getCompanies().get(0);
		PersistenceGmSession session = newSession();
		Company company = session.query().entity(Company.T, stored.getId()).require();
		Fetching.fetch(session, Fetching.rootNode(Company.T, Fetching.node(Company.owners)),
				Collections.singleton(company));
		assertFalse(Company.T.getProperty(Company.owners).isAbsent(company));

		AtomicInteger queries = new AtomicInteger();
		EntityGraphNode deeper = Fetching.rootNode(Company.T,
				Fetching.node(Company.owners, Fetching.node(Person.address, Fetching.node(Address.city))));
		FetchQueryFactory countingFactory = countingFactory(session, queries);
		Fetching.build(session, deeper).queryFactory(countingFactory).fetchMissing(Collections.singleton(company));

		assertEquals("Only the two missing levels below owners should be queried", 2, queries.get());
		for (Person owner : company.getOwners()) {
			assertNotNull(owner.getAddress().getCity());
		}
		Fetching.build(session, deeper).queryFactory(countingFactory).fetchMissing(Collections.singleton(company));
		assertEquals(2, queries.get());
	}

	@Test
	public void fetchMissingKeepsDetachedIdentityAcrossProperties() {
		PersistenceGmSession session = newSession();
		List<Company> companies = Fetching.fetchDetached(session,
				Fetching.rootNode(Company.T, Fetching.node(Company.address)), lazySeeder.get().getIdmCompanies());
		EntityGraphNode graph = Fetching.rootNode(Company.T,
				Fetching.node(Company.lawyer), Fetching.node(Company.owners));

		Fetching.fetchMissing(session, graph, companies);

		assertSame(companies.get(0).getLawyer(), companies.get(1).getOwners().iterator().next());
	}

	private FetchQueryFactory countingFactory(PersistenceGmSession session, AtomicInteger queries) {
		FetchQueryFactory delegate = new GmSessionFetchQueryFactory(session);
		return new FetchQueryFactory() {
			@Override
			public FetchQuery createQuery(EntityType<?> entityType, String defaultPartition, FetchQueryOptions options) {
				FetchQuery query = delegate.createQuery(entityType, defaultPartition, options);
				return new FetchQuery() {
					@Override
					public com.braintribe.gm.graphfetching.api.query.FetchSource from() {
						return query.from();
					}

					@Override
					public FetchResults fetchFor(java.util.Set<Object> entityIds) {
						queries.incrementAndGet();
						return query.fetchFor(entityIds);
					}

					@Override
					public String stringify() {
						return query.stringify();
					}
				};
			}

			@Override
			public boolean supportsSubTypeJoin() {
				return delegate.supportsSubTypeJoin();
			}
		};
	}
}
