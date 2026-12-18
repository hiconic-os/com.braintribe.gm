package dev.hiconic.template.impl.vd;

import java.util.Date;

import com.braintribe.gm.model.reason.Maybe;
import com.braintribe.gm.model.reason.Reason;
import com.braintribe.gm.model.reason.essential.InvalidArgument;
import com.braintribe.model.generic.reflection.GenericModelType;
import com.braintribe.model.generic.reflection.SimpleTypes;
import com.braintribe.model.time.TimeSpan;

import dev.hiconic.template.api.TemplateEvaluationContext;
import dev.hiconic.template.api.ValidationContext;
import dev.hiconic.template.api.VdEvaluator;
import dev.hiconic.template.impl.TemplateTimeOperations;
import dev.hiconic.template.impl.TemplateTemporalProjection;
import dev.hiconic.temporal.model.TemporalValue;
import dev.hiconic.template.model.core.vd.ArithmeticOperation;
import dev.hiconic.template.model.core.vd.Subtract;

public class SubtractEvaluator implements VdEvaluator<Subtract, Object> {
	@Override
	public Maybe<Object> transform(TemplateEvaluationContext context, Subtract subtract) {
		Object left = subtract.getLeft(), right = subtract.getRight();
		if (left instanceof Date date && right instanceof Date other)
			return cast(TemplateTimeOperations.difference(date, other));
		if (left instanceof Date date && right instanceof TimeSpan span)
			return cast(TemplateTimeOperations.shift(date, span, true));
		if (left instanceof TemporalValue temporal && right instanceof TimeSpan span)
			return cast(TemplateTemporalProjection.shift(temporal, span, true));
		if (left instanceof TemporalValue temporal && right instanceof TemporalValue other
				&& temporal.entityType() == other.entityType())
			return cast(TemplateTimeOperations.difference(temporal.getValue(), other.getValue()));
		if (left instanceof TimeSpan first && right instanceof TimeSpan second)
			return cast(TemplateTimeOperations.combine(first, second, true));
		return Maybe.complete(NumericOperations.subtract(left, right));
	}

	@Override
	public Reason complete(ValidationContext context, Subtract subtract) {
		GenericModelType left = VdValidation.getType(context, subtract, ArithmeticOperation.left);
		GenericModelType right = VdValidation.getType(context, subtract, ArithmeticOperation.right);
		if (left == SimpleTypes.TYPE_DATE && right == SimpleTypes.TYPE_DATE)
			subtract.setTypeSignature(TimeSpan.T.getTypeSignature());
		else if (left == SimpleTypes.TYPE_DATE && right == TimeSpan.T)
			subtract.setTypeSignature(SimpleTypes.TYPE_DATE.getTypeSignature());
		else if (TemplateTemporalProjection.isTemporal(left) && right == TimeSpan.T)
			subtract.setTypeSignature(left.getTypeSignature());
		else if (TemplateTemporalProjection.isTemporal(left) && left == right)
			subtract.setTypeSignature(TimeSpan.T.getTypeSignature());
		else if (left == TimeSpan.T && right == TimeSpan.T)
			subtract.setTypeSignature(TimeSpan.T.getTypeSignature());
		else if (VdValidation.isNumeric(left) && VdValidation.isNumeric(right))
			subtract.setTypeSignature(AbstractArithmeticEvaluator.numericResultType(left, right).getTypeSignature());
		else return InvalidArgument.create("Subtract requires two numbers, Date - Date, Date - TimeSpan or TimeSpan - TimeSpan");
		return null;
	}

	@SuppressWarnings("unchecked")
	private static Maybe<Object> cast(Maybe<?> result) { return (Maybe<Object>) result; }
}
