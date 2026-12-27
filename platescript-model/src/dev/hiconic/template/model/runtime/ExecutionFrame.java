package dev.hiconic.template.model.runtime;

import java.util.List;
import com.braintribe.model.generic.GenericEntity;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import dev.hiconic.template.model.core.vd.Each;
import dev.hiconic.template.model.core.vd.ExpressionBlock;
import dev.hiconic.template.model.core.vd.RepeatValue;
import dev.hiconic.template.model.core.vd.WhileValue;

/** Cursor and result for a lexical block or an iterable loop. */
public interface ExecutionFrame extends GenericEntity {
	EntityType<ExecutionFrame> T = EntityTypes.T(ExecutionFrame.class);
	ExpressionBlock getBlock();
	void setBlock(ExpressionBlock block);
	Each getEach();
	void setEach(Each each);
	WhileValue getWhileLoop();
	void setWhileLoop(WhileValue whileLoop);
	RepeatValue getRepeatLoop();
	void setRepeatLoop(RepeatValue repeatLoop);
	int getRepeatCount();
	void setRepeatCount(int repeatCount);
	int getNextExpression();
	void setNextExpression(int nextExpression);
	int getNextIteration();
	void setNextIteration(int nextIteration);
	List<Object> getItems();
	void setItems(List<Object> items);
	boolean getDiscardResult();
	void setDiscardResult(boolean discardResult);
	Object getLastValue();
	void setLastValue(Object lastValue);
}
