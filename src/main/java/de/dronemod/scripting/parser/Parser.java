package de.dronemod.scripting.parser;

import de.dronemod.scripting.lexer.Token;
import de.dronemod.scripting.lexer.TokenType;
import de.dronemod.scripting.parser.ast.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;



public class Parser {

    private final List<Token> tokens;
    private int position = 0;

    public Parser(List<Token> tokens) {
        this.tokens = List.copyOf(Objects.requireNonNull(tokens));
    }

    public List<Statement> parse() {
        List<Statement> statements = new ArrayList<>();

        while (!check(TokenType.EOF)) {
            skipNewlines();

            if (check(TokenType.EOF)) {
                break;
            }

            Statement statement = parseStatement();
            statements.add(statement);

            if (!(statement instanceof IfStatement
                    || statement instanceof ForStatement
                    || statement instanceof WhileStatement)
                    && !check(TokenType.NEWLINE)
                    && !check(TokenType.EOF)) {
                Token token = peek();
                throw new ParserException(
                        "Expected end of statement",
                        token.getLine(),
                        token.getColumn()
                );
            }
        }

        return statements;
    }

    private Statement parseStatement() {
        if (check(TokenType.WHILE)) {
            return parseWhileStatement();
        }

        if (check(TokenType.FOR)) {
            return parseForStatement();
        }

        if (check(TokenType.IF)) {
            return parseIfStatement();
        }

        if (check(TokenType.BREAK)) {
            return parseBreakStatement();
        }

        if (check(TokenType.CONTINUE)) {
            return parseContinueStatement();
        }

        if (peek().getType() == TokenType.IDENTIFIER) {
            if (peekNext().getType() == TokenType.ASSIGN) {
                return parseAssignment();
            }
            else if (
                    peekNext().getType() == TokenType.PLUS_ASSIGN ||
                            peekNext().getType() == TokenType.MINUS_ASSIGN ||
                            peekNext().getType() == TokenType.MULTIPLY_ASSIGN ||
                            peekNext().getType() == TokenType.DIVIDE_ASSIGN
            ) {
                return parseCompoundAssignment();
            }
        }

        Expression expression = parseExpression();
        return new ExpressionStatement(expression,
                expression.getLine(),
                expression.getColumn());
    }

    private Token peek() {
        return tokens.get(position);
    }

    private Token advance() {
        Token currentToken = peek();

        if (currentToken.getType() != TokenType.EOF) {
            position++;
        }

        return currentToken;
    }

    private boolean check(TokenType type) {
        return peek().getType() == type;
    }

    private Token consume(TokenType type, String message) {
        if (type == peek().getType()) {
            return advance();
        }
        else {
            Token token = peek();
            throw new ParserException(message, token.getLine(), token.getColumn());
        }
    }

    private boolean match(TokenType... types) {
        for (TokenType tokenType : types) {
            if (tokenType == peek().getType()) {
                advance();
                return true;
            }
        }

        return false;
    }

    private void skipNewlines() {
        while (match(TokenType.NEWLINE)) {
            //consume all consecutive newlines
        }
    }

    private Token peekNext() {
        if (position + 1 >= tokens.size()) {
            return tokens.get(position);
        }

        return tokens.get(position + 1);
    }

    private AssignmentStatement parseAssignment() {
        Token variable = consume(TokenType.IDENTIFIER, "Identifier expected");
        consume(TokenType.ASSIGN, "Assign expected");

        return new AssignmentStatement(variable.getValue(), parseExpression(),
                 variable.getLine(),
                variable.getColumn());
    }

    private Expression parseExpression() {
        return parseOr();
    }

    private Expression parsePrimary() {
        Token token = peek();
        switch (token.getType()) {
            case INTEGER:
                advance();
                return new LiteralExpression(
                        Integer.parseInt(token.getValue()),
                        token.getLine(),
                        token.getColumn()
                );
            case FLOAT:
                advance();
                return new LiteralExpression(
                        Double.parseDouble(token.getValue()),
                        token.getLine(),
                        token.getColumn()
                );
            case STRING:
                advance();
                return new LiteralExpression(token.getValue(),
                        token.getLine(),
                        token.getColumn());
            case TRUE:
                advance();
                return new LiteralExpression(true,
                        token.getLine(),
                        token.getColumn());
            case FALSE:
                advance();
                return new LiteralExpression(false,
                        token.getLine(),
                        token.getColumn());
            case IDENTIFIER:
                advance();
                Expression expression = new VariableExpression(token.getValue(),
                        token.getLine(),
                        token.getColumn());

                if (check(TokenType.DOT)) {
                    consume(TokenType.DOT, "Expected '.'");
                    Token member = consume(TokenType.IDENTIFIER, "Expected member name");

                    expression = new MemberExpression(expression,
                            member.getValue(),
                            token.getLine(),
                            token.getColumn());
                }
                else if (check(TokenType.LEFT_PAREN)) {
                    List<Expression> arguments = new ArrayList<>();
                    consume(TokenType.LEFT_PAREN, "Expected '('");
                    if (check(TokenType.RIGHT_PAREN)) {
                        advance();
                        expression = new CallExpression(expression,
                                arguments,
                                token.getLine(),
                                token.getColumn());
                    }
                    else {
                        while (true) {
                            arguments.add(parseExpression());

                            if (!match(TokenType.COMMA)) {
                                break;
                            }
                        }

                        consume(TokenType.RIGHT_PAREN, "Expected ')'");
                        expression = new CallExpression(expression,
                                arguments,
                                token.getLine(),
                                token.getColumn());
                    }
                }

                return expression;
            case LEFT_PAREN:
                consume(TokenType.LEFT_PAREN, "Expected '('");

                Expression innerExpression = parseExpression();

                consume(TokenType.RIGHT_PAREN, "Expected ')'");
                return innerExpression;
            default:
                throw new ParserException("Expected expression", token.getLine(), token.getColumn());
        }
    }

    private Expression parseTerm() {
        Expression expression = parseFactor();
        while (check(TokenType.PLUS) || check(TokenType.MINUS)) {
            Token operator = peek();
            advance();

            Expression expression2 = parseFactor();

            expression = new BinaryExpression(
                    expression,
                    operator.getType(),
                    expression2,
                    operator.getLine(),
                    operator.getColumn()
            );
        }

        return expression;
    }

    private Expression parseFactor() {
        Expression expression = parseUnary();

        while (check(TokenType.MULTIPLY) || check(TokenType.DIVIDE) || check(TokenType.MODULO)) {
            Token operator = peek();
            advance();

            Expression expression2 = parseUnary();

            expression = new BinaryExpression(
                    expression,
                    operator.getType(),
                    expression2,
                    operator.getLine(),
                    operator.getColumn()
            );
        }

        return expression;
    }

    private Expression parsePower() {
        Expression expression = parsePrimary();

        if (match(TokenType.POWER)) {
            Token operator = tokens.get(position - 1);
            Expression expression2 = parseUnary();

            return new BinaryExpression(
                    expression,
                    operator.getType(),
                    expression2,
                    operator.getLine(),
                    operator.getColumn()
            );
        }

        return expression;
    }

    private Expression parseUnary() {
        if (match(TokenType.MINUS)) {
            Token operator = tokens.get(position - 1);
            Expression operand = parseUnary();

            return new UnaryExpression(operand,
                    operator.getType(),
                    operator.getLine(),
                    operator.getColumn());
        }

        return parsePower();
    }

    private Expression parseComparison() {
        Expression expression = parseTerm();

        while (match(
                TokenType.EQUALS,
                TokenType.NOT_EQUALS,
                TokenType.GREATER,
                TokenType.LESS,
                TokenType.GREATER_EQUAL,
                TokenType.LESS_EQUAL
        )) {
            Token operator = tokens.get(position - 1);
            Expression expression2 = parseTerm();

            expression = new BinaryExpression(expression,
                    operator.getType(),
                    expression2,
                    operator.getLine(),
                    operator.getColumn());
        }

        return expression;
    }

    private Expression parseNot() {
        if (match(TokenType.NOT)) {
            Token operator = tokens.get(position - 1);
            Expression operand = parseNot();

            return new UnaryExpression(operand,
                    operator.getType(),
                    operator.getLine(),
                    operator.getColumn());
        }

        return parseComparison();
    }

    private Expression parseAnd() {
        Expression expression = parseNot();

        while (match(TokenType.AND)) {
            Token operator = tokens.get(position - 1);
            Expression expression2 = parseNot();

            expression = new BinaryExpression(
                    expression,
                    operator.getType(),
                    expression2,
                    operator.getLine(),
                    operator.getColumn()
            );
        }

        return expression;
    }

    private Expression parseOr() {
        Expression expression = parseAnd();

        while (match(TokenType.OR)) {
            Token operator = tokens.get(position - 1);
            Expression expression2 = parseAnd();

            expression = new BinaryExpression(
                    expression,
                    operator.getType(),
                    expression2,
                    operator.getLine(),
                    operator.getColumn()
            );
        }

        return expression;
    }

    private CompoundAssignmentStatement parseCompoundAssignment() {
        Token variable = consume(TokenType.IDENTIFIER, "Identifier expected");

        if (!match(
                TokenType.PLUS_ASSIGN,
                TokenType.MINUS_ASSIGN,
                TokenType.MULTIPLY_ASSIGN,
                TokenType.DIVIDE_ASSIGN
        )) {
            throw new ParserException(
                    "Expected compound assignment operator",
                    peek().getLine(),
                    peek().getColumn()
            );
        }

        Token operator = tokens.get(position - 1);

        return new CompoundAssignmentStatement(
                variable.getValue(),
                operator.getType(),
                parseExpression(),
                variable.getLine(),
                variable.getColumn()
        );
    }

    private BlockStatement parseBlock(int line, int column) {
        consume(TokenType.INDENT, "Indent expected");

        List<Statement> statements = new ArrayList<>();

        while (!check(TokenType.DEDENT)) {
            if (check(TokenType.EOF)) {
                throw new ParserException(
                        "Block not correctly closed",
                        peek().getLine(),
                        peek().getColumn()
                );
            }

            skipNewlines();

            if (check(TokenType.EOF)) {
                throw new ParserException(
                        "Block not correctly closed",
                        peek().getLine(),
                        peek().getColumn()
                );
            }

            if (check(TokenType.DEDENT)) {
                break;
            }

            statements.add(parseStatement());
        }

        consume(TokenType.DEDENT, "Dedent expected");

        return new BlockStatement(statements, line, column);
    }

    private IfStatement parseIfStatement() {
        BlockStatement elseBlock = null;
        Token token = consume(TokenType.IF, "If expected");
        Expression condition = parseExpression();
        consume(TokenType.COLON, "Colon expected");
        consume(TokenType.NEWLINE, "NewLine expected");
        BlockStatement thenBlock = parseBlock(token.getLine(), token.getColumn());
        skipNewlines();

        if (match(TokenType.ELSE)) {
            consume(TokenType.COLON, "Colon expected");
            consume(TokenType.NEWLINE, "NewLine expected");
            elseBlock = parseBlock(token.getLine(), token.getColumn());
        }
        return new IfStatement(condition,
                thenBlock,
                elseBlock,
                token.getLine(),
                token.getColumn());
    }

    private ForStatement parseForStatement() {
        Token token = consume(TokenType.FOR, "For expected");
        Token variableToken = consume(TokenType.IDENTIFIER, "Identifier expected");
        VariableExpression variable = new VariableExpression(variableToken.getValue(),
                variableToken.getLine(),
                variableToken.getColumn());
        consume(TokenType.IN, "In expected");
        Expression iterable = parseExpression();
        consume(TokenType.COLON, "Colon expected");
        consume(TokenType.NEWLINE, "NewLine expected");
        BlockStatement body = parseBlock(token.getLine(), token.getColumn());
        return new ForStatement(variable,
                iterable,
                body,
                token.getLine(),
                token.getColumn());
    }

    private WhileStatement parseWhileStatement() {
        Token token = consume(TokenType.WHILE, "While expected");
        Expression condition = parseExpression();
        consume(TokenType.COLON, "Colon expected");
        consume(TokenType.NEWLINE, "NewLine expected");
        BlockStatement body = parseBlock(token.getLine(), token.getColumn());
        return new WhileStatement(condition, body, token.getLine(), token.getColumn());
    }

    private BreakStatement parseBreakStatement() {
        Token token = consume(TokenType.BREAK, "Break expected");
        return new BreakStatement(token.getLine(), token.getColumn());
    }

    private ContinueStatement parseContinueStatement() {
        Token token = consume(TokenType.CONTINUE, "Continue expected");
        return new ContinueStatement(token.getLine(), token.getColumn());
    }

}
