package de.dronemod.scripting.runtime;

public class RuntimeException extends java.lang.RuntimeException {

    private final int line;
    private final int column;

    public RuntimeException(String message) {
        super(message);
        this.line = -1;
        this.column = -1;
    }

    public RuntimeException(String message, int line, int column) {
        super(message);
        this.line = line;
        this.column = column;
    }

    public int getLine() {
        return line;
    }

    public int getColumn() {
        return column;
    }

    public boolean hasPosition() {
        return line >= 1 && column >= 1;
    }

}