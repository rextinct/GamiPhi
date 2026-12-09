package parser;

import lexer.Token;
import lexer.TokenType;

public final class SyntaxError {

    // Kinds of syntax error. Semantic errors are not reported here.
    public enum Category {
        MISSING_TOKEN,        // a required token is absent (e.g. missing ';')
        UNEXPECTED_TOKEN,     // a token cannot appear at this point
        UNEXPECTED_EOF,       // the source ended inside a construct
        INVALID_CONSTRUCT,    // the tokens do not form a valid construct
        UNSUPPORTED_TOKEN     // the lexer knows the token, but the grammar has no rule for it
    }

    private final Category category;
    private final String description;
    private final Token found;        // the token the parser was looking at
    private final String expected;    // token name or grammar construct, e.g. "EOS_DEL"
    private final int line;           // where the error is reported (1-based)
    private final int column;

    // Error located at the found token.
    public SyntaxError(Category category, String description, Token found, String expected) {
        this(category, description, found, expected, found.getLine(), found.getColumn());
    }

    // Error with an explicit location (e.g. just after the previous token).
    public SyntaxError(Category category, String description, Token found, String expected,
                       int line, int column) {
        if (category == null || description == null || found == null) {
            throw new IllegalArgumentException("Category, description and found token must not be null.");
        }
        this.category = category;
        this.description = description;
        this.found = found;
        this.expected = expected;
        this.line = line;
        this.column = column;
    }

    public Category getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public Token getFound() {
        return found;
    }

    public String getExpected() {
        return expected;
    }

    public int getLine() {
        return line;
    }

    public int getColumn() {
        return column;
    }

    // True when the parser ran out of tokens.
    public boolean isAtEof() {
        return found.getType() == TokenType.EOF;
    }

    // One-line form: [Line 3, Column 15] Missing semicolon.
    public String toShortString() {
        return "[Line " + line + ", Column " + column + "] " + description;
    }

    // Multi-line form used for the detailed report.
    public String toDetailedString() {
        StringBuilder sb = new StringBuilder();
        sb.append("SYNTAX ERROR (").append(category).append(")\n\n");
        sb.append("Line: ").append(line).append('\n');
        sb.append("Column: ").append(column).append("\n\n");
        sb.append("Unexpected token: ").append(describeFound()).append('\n');
        if (expected != null) {
            sb.append("Expected: ").append(expected).append('\n');
        }
        sb.append("\nDescription:\n").append(description).append('\n');
        return sb.toString();
    }

    // EOF has no text, so show only its type name. Other tokens show type and lexeme.
    public String describeFound() {
        if (found.getType() == TokenType.EOF) {
            return "EOF";
        }
        return found.getType() + " '" + found.getDisplayLexeme() + "'";
    }

    @Override
    public String toString() {
        return toShortString();
    }
}
