package parser;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Scanner;

import lexer.Lexer;
import lexer.Token;

// Syntax analyzer: source file -> Lexer -> token stream -> Parser -> syntax report.
// Only the FIRST syntax error is reported per run. Fix it and run again to see the next one.
// Standalone usage: SyntaxMain [file] [--tree] [--detail]
//   --tree    print the parse tree when no syntax errors are found
//   --detail  also print the error in the multi-line technical format
// The menu (gamiphi.GamiPhi) calls run(...) instead.
public class SyntaxMain {

    private static final String DEFAULT_INPUT = "samples/example.gphi";
    private static final String LINE = "================================";

    public static void main(String[] args) {
        useUtf8Console();

        boolean showTree = false;
        boolean showDetail = false;
        String fileName = null;
        for (String arg : args) {
            if (arg.equals("--tree")) {
                showTree = true;
            } else if (arg.equals("--detail")) {
                showDetail = true;
            } else if (fileName == null) {
                fileName = arg.trim();
            }
        }

        boolean valid;
        try {
            valid = run(resolveInput(fileName), showTree, showDetail);
        } catch (IOException e) {
            System.err.println("File error: " + e.getMessage());
            System.exit(2);
            return;
        }
        System.exit(valid ? 0 : 1);
    }

    // Analyzes one file and prints the report. Returns true when there are no
    // lexical and no syntax errors. Never calls System.exit.
    public static boolean run(Path path, boolean showTree, boolean showDetail) throws IOException {
        String source = new String(Files.readAllBytes(path), StandardCharsets.UTF_8);

        // 1. Lexical analysis (existing Lexer)
        Lexer lexer = new Lexer(source);
        List<Token> tokens = lexer.tokenize();
        List<Lexer.LexicalError> lexErrors = lexer.getErrors();

        // 2. Syntax analysis. Lexical errors are reported separately; the Parser
        //    drops ERROR tokens. Parsing stops at the first syntax error.
        Parser parser = new Parser(tokens);
        ParseNode tree = parser.parse();
        List<SyntaxError> synErrors = parser.getErrors();

        // 3. Report
        System.out.println(LINE);
        System.out.println("GamiPhi Syntax Analyzer");
        System.out.println(LINE);
        System.out.println();
        System.out.println("File: " + path);
        System.out.println();
        System.out.println("Lexical Analysis: " + (lexErrors.isEmpty() ? "SUCCESS" : "FAILED"));
        System.out.println("Syntax Analysis: " + (synErrors.isEmpty() ? "SUCCESS" : "FAILED"));
        System.out.println();

        if (!lexErrors.isEmpty()) {
            System.out.println("Lexical Errors:");
            for (Lexer.LexicalError e : lexErrors) {
                System.out.println("[Line " + e.getLine() + ", Column " + e.getColumn() + "] "
                        + e.getDescription() + " (" + e.getDisplayLexeme() + ")");
            }
            System.out.println();
            System.out.println("Total Lexical Errors: " + lexErrors.size());
            System.out.println("(Tokens with lexical errors were skipped during parsing.)");
            System.out.println();
        }

        if (synErrors.isEmpty()) {
            System.out.println("No syntax errors found.");
            if (showTree) {
                System.out.println();
                System.out.println("Parse Tree:");
                System.out.print(tree.toTreeString());
            }
        } else {
            SyntaxError first = synErrors.get(0);
            System.out.println(ErrorContext.format(source, first, 1));
            if (showDetail) {
                System.out.println(first.toDetailedString());
            }
            System.out.println("Parsing stopped at the first syntax error.");
            System.out.println("Fix it and run the analyzer again to check for the next one.");
        }

        boolean valid = lexErrors.isEmpty() && synErrors.isEmpty();
        System.out.println();
        System.out.println("Result: " + (valid ? "VALID" : "INVALID"));
        return valid;
    }

    // Uses the given name, or asks the user (Enter = default sample file).
    private static Path resolveInput(String name) throws IOException {
        if (name == null || name.isEmpty()) {
            System.out.print("Enter the GamiPhi source file (press Enter for '" + DEFAULT_INPUT + "'): ");
            System.out.flush();
            try (Scanner scanner = new Scanner(System.in)) {
                name = scanner.hasNextLine() ? scanner.nextLine().trim() : "";
            }
            if (name.isEmpty()) {
                name = DEFAULT_INPUT;
            }
        }
        Path path = Paths.get(name);
        if (!Files.isRegularFile(path)) {
            throw new IOException("Source file not found: " + name);
        }
        return path;
    }

    // Same console setup as lexer.Main, so unusual characters print correctly.
    public static void useUtf8Console() {
        try {
            System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), true, "UTF-8"));
            System.setErr(new PrintStream(new FileOutputStream(FileDescriptor.err), true, "UTF-8"));
        } catch (IOException e) {
            // Falls back to the default console encoding.
        }
    }
}
