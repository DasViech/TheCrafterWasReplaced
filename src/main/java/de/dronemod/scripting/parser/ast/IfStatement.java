package de.dronemod.scripting.parser.ast;

import java.util.Objects;

public class IfStatement extends Statement {

    private final Expression condition;
    private final BlockStatement thenBlock;
    private final BlockStatement elseBlock;

    public IfStatement(
            Expression condition,
            BlockStatement thenBlock,
            BlockStatement elseBlock,
            int line,
            int column
    ) {
        super(line, column);
        this.condition = Objects.requireNonNull(condition);
        this.thenBlock = Objects.requireNonNull(thenBlock);
        this.elseBlock = elseBlock;
    }

    public Expression getCondition() {
        return condition;
    }

    public BlockStatement getThenBlock() {
        return thenBlock;
    }

    public BlockStatement getElseBlock() {
        return elseBlock;
    }

}
