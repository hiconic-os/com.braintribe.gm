package dev.hiconic.template.impl.vd;

import java.util.Date;

import com.braintribe.gm.model.reason.Maybe;
import com.braintribe.gm.model.reason.Reason;
import com.braintribe.gm.model.reason.essential.InvalidArgument;
import com.braintribe.model.generic.reflection.GenericModelType;
import com.braintribe.model.generic.reflection.SimpleTypes;
import com.braintribe.model.generic.reflection.TypeCode;
import com.braintribe.model.time.TimeSpan;

import dev.hiconic.template.api.TemplateEvaluationContext;
import dev.hiconic.template.api.ValidationContext;
import dev.hiconic.template.api.VdEvaluator;
import dev.hiconic.template.model.core.vd.Add;
import dev.hiconic.template.model.core.vd.ArithmeticOperation;
import dev.hiconic.template.impl.TemplateTimeOperations;
import dev.hiconic.template.impl.TemplateTemporalProjection;
import dev.hiconic.temporal.model.TemporalValue;

/** Addition is numeric unless one scalar operand is a string. */
public class AddEvaluator implements VdEvaluator<Add, Object> {
	@Override
	public Maybe<Object> transform(TemplateEvaluationContext context, Add add) {
		Object left = add.getLeft();
		Object right = add.getRight();
		if (left instanceof String || right instanceof String)
			return Maybe.complete(String.valueOf(left) + String.valueOf(right));
		if (left instanceof Date date && right instanceof TimeSpan span)
			return cast(TemplateTimeOperations.shift(date, span, false));
		if (left instanceof TemporalValue temporal && right instanceof TimeSpan span)
			return cast(TemplateTemporalProjection.shift(temporal, span, false));
		if (left instanceof TimeSpan first && right instanceof TimeSpan second)
			return cast(TemplateTimeOperations.combine(first, second, false));
		return Maybe.complete(NumericOperations.add(left, right));
	}

	@Override
	public Reason complete(ValidationContext context, Add add) {
		GenericModelType left = VdValidation.getType(context, add, ArithmeticOperation.left);
		GenericModelType right = VdValidation.getType(context, add, ArithmeticOperation.right);
		if (left == null || right == null)
			return InvalidArgument.create("Add operands must have known types");
		if (left.getTypeCode() == TypeCode.stringType || right.getTypeCode() == TypeCode.stringType) {
			if (!scalar(left) || !scalar(right))
				return InvalidArgument.create("String concatenation requires scalar operands, but got "
						+ left.getTypeSignature() + " and " + right.getTypeSignature());
			add.setTypeSignature(SimpleTypes.TYPE_STRING.getTypeSignature());
			return null;
		}
		if (left == SimpleTypes.TYPE_DATE && right == TimeSpan.T) {
			add.setTypeSignature(SimpleTypes.TYPE_DATE.getTypeSignature());
			return null;
		}
		if (TemplateTemporalProjection.isTemporal(left) && right == TimeSpan.T) {
			add.setTypeSignature(left.getTypeSignature());
			return null;
		}
		if (left == TimeSpan.T && right == TimeSpan.T) {
			add.setTypeSignature(TimeSpan.T.getTypeSignature());
			return null;
		}
		if (!VdValidation.isNumeric(left) || !VdValidation.isNumeric(right))
			return InvalidArgument.create("Add requires two numbers or a string and a scalar, but got "
					+ left.getTypeSignature() + " and " + right.getTypeSignature());
		add.setTypeSignature(AbstractArithmeticEvaluator.numericResultType(left, right).getTypeSignature());
		return null;
	}

	@SuppressWarnings("unchecked")
	private static Maybe<Object> cast(Maybe<?> result) { return (Maybe<Object>) result; }

	private static boolean scalar(GenericModelType type) {
		return switch (type.getTypeCode()) {
			case stringType, booleanType, integerType, longType, floatType, doubleType, decimalType, dateType, enumType -> true;
			default -> false;
		};
	}
}
