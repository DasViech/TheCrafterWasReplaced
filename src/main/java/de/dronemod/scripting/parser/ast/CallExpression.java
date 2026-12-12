package de.dronemod.scripting.parser.ast;

import java.util.List;
import java.util.Objects;

public class CallExpression extends Expression {

    private final Expression callee;
    private final List<Expression> arguments;

    public CallExpression(Expression callee, List<Expression> arguments, int line, int column) {
        super(line, column);
        this.callee = Objects.requireNonNull(callee);
        this.arguments = List.copyOf(Objects.requireNonNull(arguments));
    }

    public Expression getCallee() {
        return callee;
    }

    public List<Expression> getArguments() {
        return arguments;
    }

}
