package de.dronemod.scripting.parser.ast;

public abstract class Expression {
    private final int line;
    private final int column;

    public Expression(int line, int column) {
        this.line = line;
        this.column = column;
    }

    public int getLine() {
        return line;
    }

    public int getColumn() {
        return column;
    }

}
