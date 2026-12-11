import java.util.List;
import java.util.Scanner;

/** Console menu for the Library Management System. */
public class Main {
    private static final Scanner sc = new Scanner(System.in);
    private static final LibraryOperations library = new LibraryDAO();

    public static void main(String[] args) {
        System.out.println("=== Library Management System ===");
        boolean running = true;
        while (running) {
            System.out.println("\n1. Admin menu\n2. Member menu\n0. Exit");
            switch (readInt("Choose: ")) {
                case 1 -> adminMenu(new Admin("Librarian"));
                case 2 -> memberLogin();
                case 0 -> running = false;
                default -> System.out.println("Invalid choice.");
            }
        }
        System.out.println("Goodbye!");
    }

    // ---------------- Admin ----------------
    private static void adminMenu(Person admin) {
        System.out.println("\nLogged in as " + admin);
        boolean back = false;
        while (!back) {
            System.out.println("\n--- Admin ---\n1. Add book\n2. View all books\n3. Search books\n"
                    + "4. Update book\n5. Delete book\n6. Add member\n0. Back");
            int choice = readInt("Choose: ");
            try {
                switch (choice) {
                    case 1 -> {
                        String title = readText("Title: ");
                        String author = readText("Author: ");
                        library.addBook(title, author, readInt("Copies: "));
                        System.out.println("Book added.");
                    }
                    case 2 -> printBooks(library.getAllBooks());
                    case 3 -> printBooks(library.searchBooks(readText("Keyword: ")));
                    case 4 -> {
                        int id = readInt("Book ID: ");
                        String title = readText("New title: ");
                        library.updateBook(id, title, readText("New author: "));
                        System.out.println("Book updated.");
                    }
                    case 5 -> {
                        library.deleteBook(readInt("Book ID: "));
                        System.out.println("Book deleted.");
                    }
                    case 6 -> System.out.println("Member added with ID " + library.addMember(readText("Name: ")));
                    case 0 -> back = true;
                    default -> System.out.println("Invalid choice.");
                }
            } catch (LibraryException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    // ---------------- Member ----------------
    private static void memberLogin() {
        try {
            Person member = library.getMember(readInt("Enter your member ID: "));
            System.out.println("\nWelcome, " + member.getName() + " (" + member.getRole() + ")");
            memberMenu(member);
        } catch (LibraryException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private static void memberMenu(Person member) {
        boolean back = false;
        while (!back) {
            System.out.println("\n--- Member ---\n1. Search books\n2. Issue book\n3. Return book\n"
                    + "4. My issued books\n0. Back");
            int choice = readInt("Choose: ");
            try {
                switch (choice) {
                    case 1 -> printBooks(library.searchBooks(readText("Keyword: ")));
                    case 2 -> {
                        library.issueBook(readInt("Book ID: "), member.getId());
                        System.out.println("Book issued. Return within " + LibraryDAO.LOAN_DAYS + " days.");
                    }
                    case 3 -> {
                        int fine = library.returnBook(readInt("Book ID: "), member.getId());
                        System.out.println(fine > 0
                                ? "Book returned late. Fine: Rs. " + fine
                                : "Book returned on time. No fine.");
                    }
                    case 4 -> {
                        List<String> rows = library.getIssuedBooks(member.getId());
                        if (rows.isEmpty()) System.out.println("No books issued.");
                        else rows.forEach(System.out::println);
                    }
                    case 0 -> back = true;
                    default -> System.out.println("Invalid choice.");
                }
            } catch (LibraryException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    // ---------------- Helpers ----------------
    private static void printBooks(List<Book> books) {
        if (books.isEmpty()) System.out.println("No books found.");
        else books.forEach(System.out::println);
    }

    private static String readText(String prompt) {
        System.out.print(prompt);
        return sc.nextLine().trim();
    }

    private static int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return Integer.parseInt(sc.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number.");
            }
        }
    }
}
