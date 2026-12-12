package de.dronemod.scripting.runtime;

import de.dronemod.scripting.parser.ast.*;
import de.dronemod.scripting.lexer.TokenType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class Interpreter {

    private Environment environment;
    private int loopDepth = 0;

    public Interpreter() {

    }

    public void interpret(List<Statement> statements) {
        environment = new Environment();

        for (Statement statement : statements) {
            execute(statement);
        }
    }

    private void execute(Statement statement) {
        if (statement instanceof AssignmentStatement assignmentStatement) {
            Object value = evaluate(assignmentStatement.getValue());

            if (environment.contains(assignmentStatement.getName())) {
                environment.assign(assignmentStatement.getName(), value);
            }
            else {
                environment.define(assignmentStatement.getName(), value);
            }
        }
        else if (statement instanceof BlockStatement blockStatement) {
            for (Statement innerStatement : blockStatement.getStatements()) {
                execute(innerStatement);
            }
        }
        else if (statement instanceof IfStatement ifStatement) {
            Object condition = evaluate(ifStatement.getCondition());
            if (!(condition instanceof Boolean)) {
                throw new RuntimeException(
                        "If condition must be a boolean",
                        ifStatement.getLine(),
                        ifStatement.getColumn()
                );
            }
            if ((Boolean) condition) {
                execute(ifStatement.getThenBlock());
            }
            else if (ifStatement.getElseBlock() != null) {
                execute(ifStatement.getElseBlock());
            }
        }
        else if (statement instanceof WhileStatement whileStatement) {
            loopDepth++;

            try {
                while (true) {
                    Object condition = evaluate(whileStatement.getCondition());
                    if (!(condition instanceof Boolean)) {
                        throw new RuntimeException(
                                "While condition must be a boolean",
                                whileStatement.getLine(),
                                whileStatement.getColumn()
                        );
                    }
                    if (!(Boolean) condition) {
                        break;
                    }
                    try {
                        execute(whileStatement.getBody());
                    } catch (BreakSignal breakSignal) {
                        break;
                    } catch (ContinueSignal continueSignal) {

                    }
                }
            } finally {
                loopDepth--;
            }
        }
        else if (statement instanceof ForStatement forStatement) {
            Object iterable = evaluate(forStatement.getIterable());
            loopDepth++;

            try {
                if (!(iterable instanceof List<?> list)) {
                    throw new RuntimeException(
                            "For loop iterable must be a list",
                            forStatement.getLine(),
                            forStatement.getColumn()
                    );
                }
                String variableName = forStatement.getVariable().getName();

                for (Object value : list) {
                    if (environment.contains(variableName)) {
                        environment.assign(variableName, value);
                    }
                    else {
                        environment.define(variableName, value);
                    }
                    try {
                        execute(forStatement.getBody());
                    } catch (BreakSignal breakSignal) {
                        break;
                    } catch (ContinueSignal continueSignal) {

                    }
                }
            } finally {
                loopDepth--;
            }
        }
        else if (statement instanceof ExpressionStatement expressionStatement) {
            evaluate(expressionStatement.getExpression());
        }
        else if (statement instanceof CompoundAssignmentStatement compoundAssignmentStatement) {
            String variableName = compoundAssignmentStatement.getName();
            Object currentValue = evaluate(new VariableExpression(
                    variableName,
                    compoundAssignmentStatement.getLine(),
                    compoundAssignmentStatement.getColumn()
            ));

            LiteralExpression variableValue = new LiteralExpression(
                    currentValue,
                    compoundAssignmentStatement.getLine(),
                    compoundAssignmentStatement.getColumn()
            );
            TokenType operator = switch (compoundAssignmentStatement.getOperator()) {
                case PLUS_ASSIGN -> TokenType.PLUS;
                case MINUS_ASSIGN -> TokenType.MINUS;
                case MULTIPLY_ASSIGN -> TokenType.MULTIPLY;
                case DIVIDE_ASSIGN -> TokenType.DIVIDE;
                default -> throw new RuntimeException(
                        "Unsupported compound operator",
                        compoundAssignmentStatement.getLine(),
                        compoundAssignmentStatement.getColumn()
                );
            };
            Expression secondValue = compoundAssignmentStatement.getValue();
            Object result = evaluate(new BinaryExpression(
                    variableValue,
                    operator,
                    secondValue,
                    compoundAssignmentStatement.getLine(),
                    compoundAssignmentStatement.getColumn()
            ));

            environment.assign(variableName, result);
        }
        else if (statement instanceof BreakStatement breakStatement) {
            if (loopDepth == 0) {
                throw new RuntimeException(
                        "break can only be used inside a loop",
                        breakStatement.getLine(),
                        breakStatement.getColumn()
                );
            }
            throw new BreakSignal();
        }
        else if (statement instanceof ContinueStatement continueStatement) {
            if (loopDepth == 0) {
                throw new RuntimeException("continue can only be used inside a loop",
                        continueStatement.getLine(),
                        continueStatement.getColumn());
            }
            throw new ContinueSignal();
        }
    }

    private Object evaluate(Expression expression) {
        if (expression instanceof LiteralExpression literalExpression) {
            return literalExpression.getValue();
        }
        else if (expression instanceof VariableExpression variableExpression) {
            try {
                return environment.get(variableExpression.getName());
            } catch (RuntimeException exception) {
                if (exception.hasPosition()) {
                    throw exception;
                }

                throw new RuntimeException(
                        exception.getMessage(),
                        variableExpression.getLine(),
                        variableExpression.getColumn()
                );
            }
        }
        else if (expression instanceof BinaryExpression binaryExpression) {

            try {
                Object left = evaluate(binaryExpression.getLeft());

                if (binaryExpression.getOperator() == TokenType.AND
                        && Boolean.FALSE.equals(left)) {
                    return false;
                }

                if (binaryExpression.getOperator() == TokenType.OR
                        && Boolean.TRUE.equals(left)) {
                    return true;
                }

                Object right = evaluate(binaryExpression.getRight());
                boolean bothIntegers = left instanceof Integer && right instanceof Integer;
                switch (binaryExpression.getOperator()) {
                    case PLUS:
                        if (left instanceof String && right instanceof String) {
                            return (String) left + (String) right;
                        }
                        checkNumberOperands(left, right, binaryExpression);
                        if (bothIntegers) {
                            return ((Integer) left) + ((Integer) right);
                        }
                        return ((Number) left).doubleValue() + ((Number) right).doubleValue();
                    case MINUS:
                        checkNumberOperands(left, right, binaryExpression);
                        if (bothIntegers) {
                            return ((Integer) left) - ((Integer) right);
                        }
                        return ((Number) left).doubleValue() - ((Number) right).doubleValue();
                    case MULTIPLY:
                        checkNumberOperands(left, right, binaryExpression);
                        if (bothIntegers) {
                            return ((Integer) left) * ((Integer) right);
                        }
                        return ((Number) left).doubleValue() * ((Number) right).doubleValue();
                    case DIVIDE:
                        checkNumberOperands(left, right, binaryExpression);
                        if (((Number) right).doubleValue() == 0.0) {
                            throw new RuntimeException("Division by zero");
                        }
                        return ((Number) left).doubleValue() / ((Number) right).doubleValue();
                    case MODULO:
                        checkNumberOperands(left, right, binaryExpression);
                        if (((Number) right).doubleValue() == 0.0) {
                            throw new RuntimeException("Division by zero");
                        }
                        if (bothIntegers) {
                            return ((Integer) left) % ((Integer) right);
                        }
                        return ((Number) left).doubleValue() % ((Number) right).doubleValue();
                    case POWER:
                        checkNumberOperands(left, right, binaryExpression);
                        double result = Math.pow(
                                ((Number) left).doubleValue(),
                                ((Number) right).doubleValue()
                        );

                        if (bothIntegers && result == Math.floor(result)) {
                            return (int) result;
                        }

                        return result;
                    case EQUALS:
                        return Objects.equals(left, right);
                    case NOT_EQUALS:
                        return !Objects.equals(left, right);
                    case GREATER:
                        checkNumberOperands(left, right, binaryExpression);
                        return ((Number) left).doubleValue() > ((Number) right).doubleValue();
                    case LESS:
                        checkNumberOperands(left, right, binaryExpression);
                        return ((Number) left).doubleValue() < ((Number) right).doubleValue();

                    case GREATER_EQUAL:
                        checkNumberOperands(left, right, binaryExpression);
                        return ((Number) left).doubleValue() >= ((Number) right).doubleValue();

                    case LESS_EQUAL:
                        checkNumberOperands(left, right, binaryExpression);
                        return ((Number) left).doubleValue() <= ((Number) right).doubleValue();
                    case AND:
                        checkBooleanOperands(left, right, binaryExpression);
                        return (boolean) left && (boolean) right;
                    case OR:
                        checkBooleanOperands(left, right, binaryExpression);
                        return (boolean) left || (boolean) right;
                    default:
                        throw new RuntimeException("Unsupported binary operator");
                }
            } catch (RuntimeException exception) {
                if (exception.hasPosition()) {
                    throw exception;
                }

                throw new RuntimeException(
                        exception.getMessage(),
                        binaryExpression.getLine(),
                        binaryExpression.getColumn()
                );
            }
        }
        else if (expression instanceof UnaryExpression unaryExpression) {
            try {
                Object operand = evaluate(unaryExpression.getOperand());

                switch (unaryExpression.getOperator()) {
                    case MINUS:
                        if (operand instanceof Integer) {
                            return -(Integer) operand;
                        }
                        if (operand instanceof Double) {
                            return -((Double) operand);
                        }
                        throw new RuntimeException("Operand must be a number");

                    case NOT:
                        if (operand instanceof Boolean) {
                            return !(Boolean) operand;
                        }
                        throw new RuntimeException("Operand must be a boolean");

                    default:
                        throw new RuntimeException("Unsupported unary operator");
                }
            } catch (RuntimeException exception) {
                if (exception.hasPosition()) {
                    throw exception;
                }

                throw new RuntimeException(
                        exception.getMessage(),
                        unaryExpression.getLine(),
                        unaryExpression.getColumn()
                );
            }
        }
        else if (expression instanceof CallExpression callExpression) {
            Expression callee = callExpression.getCallee();

            if (callee instanceof VariableExpression variableExpression) {
                String functionName = variableExpression.getName();

                if (functionName.equals("range")) {
                    int argumentCount = callExpression.getArguments().size();
                    if (callExpression.getArguments().isEmpty() || argumentCount > 3) {
                        throw new RuntimeException(
                                "Expected one to three arguments",
                                callExpression.getLine(),
                                callExpression.getColumn()
                        );
                    }
                    int start = 0;
                    int stop;
                    int step = 1;

                    if (argumentCount == 1) {
                        stop = getIntegerArgument(callExpression, 0);
                    }
                    else if (argumentCount == 2) {
                        start = getIntegerArgument(callExpression, 0);
                        stop = getIntegerArgument(callExpression, 1);
                    }
                    else {
                        start = getIntegerArgument(callExpression, 0);
                        stop = getIntegerArgument(callExpression, 1);
                        step = getIntegerArgument(callExpression, 2);
                    }
                    if (step == 0) {
                        Expression stepArgument = callExpression.getArguments().get(2);

                        throw new RuntimeException(
                                "range() step cannot be zero",
                                stepArgument.getLine(),
                                stepArgument.getColumn()
                        );
                    }
                    List<Integer> iterable = new ArrayList<>();

                    for (int count = start;
                         step > 0 ? count < stop : count > stop;
                         count += step) {
                        iterable.add(count);
                    }

                    return iterable;
                }
                else if (functionName.equals("print")) {
                    if (callExpression.getArguments().size() != 1) {
                        throw new RuntimeException(
                                "Expected one argument",
                                callExpression.getLine(),
                                callExpression.getColumn()
                        );
                    }
                    Object value = evaluate(callExpression.getArguments().getFirst());
                    System.out.println(value);
                    return null;
                }
                else {
                    throw new RuntimeException(
                            "Unknown function: " + functionName,
                            callExpression.getLine(),
                            callExpression.getColumn()
                    );
                }
            }
        }
        throw new RuntimeException(
                "Unsupported expression",
                expression.getLine(),
                expression.getColumn()
        );
    }

    private void checkNumberOperands(Object left, Object right, BinaryExpression expression) {
        if (!(left instanceof Number) || !(right instanceof Number)) {
            throw new RuntimeException(
                    "Operands must be numbers",
                    expression.getLine(),
                    expression.getColumn()
            );
        }
    }

    private void checkBooleanOperands(Object left, Object right, BinaryExpression expression) {
        if (!(left instanceof Boolean) || !(right instanceof Boolean)) {
            throw new RuntimeException("Operands must be booleans",
                    expression.getLine(),
                    expression.getColumn());
        }
    }

    private int getIntegerArgument(CallExpression callExpression, int index) {
        Expression argument = callExpression.getArguments().get(index);
        Object value = evaluate(argument);

        if (!(value instanceof Integer integer)) {
            throw new RuntimeException(
                    "range() arguments must be integers",
                    argument.getLine(),
                    argument.getColumn()
            );
        }

        return integer;
    }

    public Object getVariable(String name) {
        return environment.get(name);
    }

    public Map<String, Object> getVariables() {
        return environment.getVariables();
    }

}