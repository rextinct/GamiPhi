package parser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import lexer.Token;

public final class ParseNode {

    private final String kind;                              // grammar construct, e.g. "IfStmt"
    private final Token token;                              // set for leaf nodes, otherwise null
    private final List<ParseNode> children = new ArrayList<>();

    // Interior node (a grammar rule).
    public ParseNode(String kind) {
        this(kind, null);
    }

    // Leaf node (one token) or interior node with a representative token.
    public ParseNode(String kind, Token token) {
        if (kind == null) {
            throw new IllegalArgumentException("Node kind must not be null.");
        }
        this.kind = kind;
        this.token = token;
    }

    // Adds a child and returns this node. A null child is ignored.
    public ParseNode add(ParseNode child) {
        if (child != null) {
            children.add(child);
        }
        return this;
    }

    public String getKind() {
        return kind;
    }

    public Token getToken() {
        return token;
    }

    public List<ParseNode> getChildren() {
        return Collections.unmodifiableList(children);
    }

    public boolean isLeaf() {
        return children.isEmpty();
    }

    // Indented text view of the tree, one node per line.
    public String toTreeString() {
        StringBuilder sb = new StringBuilder();
        appendTree(sb, 0);
        return sb.toString();
    }

    private void appendTree(StringBuilder sb, int depth) {
        for (int i = 0; i < depth; i++) {
            sb.append("  ");
        }
        sb.append(kind);
        if (token != null) {
            sb.append(" '").append(token.getDisplayLexeme()).append("'");
        }
        sb.append('\n');
        for (ParseNode child : children) {
            child.appendTree(sb, depth + 1);
        }
    }

    @Override
    public String toString() {
        return token == null ? kind : kind + " '" + token.getDisplayLexeme() + "'";
    }
}
