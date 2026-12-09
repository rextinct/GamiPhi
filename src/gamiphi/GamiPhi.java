package gamiphi;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Scanner;
import parser.SyntaxMain;

// Terminal menu: pick the Lexer or the Syntax Analyzer, type a file name, read the result.
// The menu returns after every run. Choose 0 to exit.
public class GamiPhi {

    // Folders searched for the typed file name, in this order ("" = the folder you ran from).
    private static final String[] FOLDERS = {"", "samples", "tests/valid", "tests/invalid", "tests"};
    private static final String EXTENSION = ".gphi";

    public static void main(String[] args) {
        SyntaxMain.useUtf8Console();
        Scanner in = new Scanner(System.in);

        while (true) {
            printMenu();
            String choice = readLine(in);
            if (choice == null || choice.equals("0")) {
                System.out.println("Goodbye.");
                return;
            }
            if (!choice.equals("1") && !choice.equals("2")) {
                System.out.println("Please type 1, 2 or 0.\n");
                continue;
            }

            System.out.print("Enter the example file name (Enter = back to the menu): ");
            System.out.flush();
            String name = readLine(in);
            if (name == null) {
                return;
            }
            if (name.isEmpty()) {
                System.out.println();
                continue;
            }

            Path file = findFile(name);
            if (file == null) {
                System.out.println("File not found: " + name);
                System.out.println("Searched the current folder, samples, tests/valid, tests/invalid and tests"
                        + " (with and without " + EXTENSION + ").\n");
                continue;
            }

            System.out.println();
            try {
                if (choice.equals("1")) {
                    lexer.Main.main(new String[] {file.toString()});
                } else {
                    SyntaxMain.run(file, false, false);
                }
            } catch (IOException e) {
                System.out.println("File error: " + e.getMessage());
            } catch (RuntimeException e) {
                System.out.println("Unexpected error: " + e);
            }
            System.out.println("\n--------------------------------\n");
        }
    }

    private static void printMenu() {
        System.out.println("================================");
        System.out.println("GamiPhi");
        System.out.println("================================");
        System.out.println("  1. Lexical Analyzer");
        System.out.println("  2. Syntax Analyzer");
        System.out.println("  0. Exit");
        System.out.println();
        System.out.print("Choose an option: ");
        System.out.flush();
    }

    // Returns the trimmed line, or null when the input has ended.
    private static String readLine(Scanner in) {
        return in.hasNextLine() ? in.nextLine().trim() : null;
    }

    // Tries the name as typed, then with ".gphi" added, in each folder.
    private static Path findFile(String name) {
        String[] names = name.toLowerCase().endsWith(EXTENSION)
                ? new String[] {name}
                : new String[] {name, name + EXTENSION};
        for (String n : names) {
            for (String folder : FOLDERS) {
                try {
                    Path p = folder.isEmpty() ? Paths.get(n) : Paths.get(folder, n);
                    if (Files.isRegularFile(p)) {
                        return p;
                    }
                } catch (InvalidPathException e) {
                    // The typed name is not a valid path: treat it as not found.
                }
            }
        }
        return null;
    }
}
