package com.braintribe.gm.graphfetching;

import static org.junit.Assert.*;

import java.util.Arrays;
import java.util.List;

import org.junit.Test;

import com.braintribe.gm._GraphFetchingTestModel_;
import com.braintribe.gm.graphfetching.api.FetchParallelization;
import com.braintribe.gm.graphfetching.api.Fetching;
import com.braintribe.gm.graphfetching.processing.util.FetchingTools;
import com.braintribe.gm.graphfetching.test.model.data.*;
import com.braintribe.model.generic.GMF;
import com.braintribe.model.meta.GmMetaModel;
import com.braintribe.model.processing.meta.oracle.BasicModelOracle;
import com.braintribe.model.processing.session.api.persistence.PersistenceGmSession;
import com.braintribe.testing.tools.gm.GmTestTools;

public class PolymorphicRootFetchingTest {
	@Test(timeout = 20000)
	public void rootSubtypesFetchTheirOwnReferencesAndCollectionsAndKeepCycles() {
		GmMetaModel model = GMF.getTypeReflection().getModel(_GraphFetchingTestModel_.name).getMetaModel();
		PersistenceGmSession session = GmTestTools.newSession(GmTestTools.newSmoodAccessMemoryOnly("polymorphic-root-test", model));
		FileSource file = session.create(FileSource.T); file.setId(1L);
		InmemorySource memory = session.create(InmemorySource.T); memory.setId(2L);
		ChunkedSource chunks = session.create(ChunkedSource.T); chunks.setId(3L);
		FileReference reference = session.create(FileReference.T); reference.setId(4L); reference.setPath("prefetched/file");
		StringEncodedBinaryData binary = session.create(StringEncodedBinaryData.T); binary.setId(5L); binary.setData("data");
		file.setReference(reference);
		memory.setBinaryData(binary);
		chunks.getChunks().addAll(Arrays.asList(file, memory, chunks));
		session.commit();
		BasicModelOracle oracle = new BasicModelOracle(model);
		assertEquals("The old builder keeps its exact root semantics", 1, Fetching.reachable(DataSource.T).polymorphy(oracle).build().entityNodes().size());
		for (FetchParallelization mode : FetchParallelization.values()) {
			for (int threshold : new int[] {0, 8}) {
				List<DataSource> roots = Arrays.asList(FetchingTools.cloneDetachment(file), FetchingTools.cloneDetachment(memory), FetchingTools.cloneDetachment(chunks));
				com.braintribe.gm.graphfetching.api.node.AbstractEntityGraphNode graph = Fetching.reachable(DataSource.T).polymorphy(oracle).buildPolymorphic();
				assertTrue(graph.entityNodes().size() > 1);
				Fetching.build(session, graph).toOneJoinThreshold(threshold).parallelization(mode).bulkSize(1).fetch(roots);
				assertEquals("prefetched/file", ((FileSource) roots.get(0)).getReference().getPath());
				assertEquals("data", ((InmemorySource) roots.get(1)).getBinaryData().getData());
				List<DataSource> children = ((ChunkedSource) roots.get(2)).getChunks();
				assertEquals(3, children.size());
				assertSame(roots.get(0), children.get(0));
				assertSame(roots.get(1), children.get(1));
				assertSame(roots.get(2), children.get(2));
			}
		}
	}
}
