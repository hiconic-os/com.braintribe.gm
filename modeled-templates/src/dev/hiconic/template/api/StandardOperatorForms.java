package dev.hiconic.template.api;

import java.util.List;

import dev.hiconic.platescript.PlateScriptOperatorForms;

/** Compatibility view of the PlateScript operator vocabulary for template consumers. */
public final class StandardOperatorForms {
    private static final List<OperatorForm> FORMS = PlateScriptOperatorForms.all().stream()
            .map(form -> new OperatorForm(form.function(), form.symbol(),
                    OperatorForm.Arity.valueOf(form.arity().name()), form.precedence(), form.operands(),
                    OperatorForm.Lowering.valueOf(form.lowering().name())))
            .toList();

    private StandardOperatorForms() {}

    public static List<OperatorForm> all() { return FORMS; }

    public static OperatorForm byFunction(String function) {
        return FORMS.stream().filter(form -> form.function().equals(function)).findFirst().orElse(null);
    }

    public static OperatorForm bySymbol(String symbol) {
        return FORMS.stream().filter(form -> form.symbol().equals(symbol)).findFirst().orElse(null);
    }

    public static OperatorForm bySymbol(String symbol, OperatorForm.Arity arity) {
        return FORMS.stream().filter(form -> form.symbol().equals(symbol) && form.arity() == arity)
                .findFirst().orElse(null);
    }
}
