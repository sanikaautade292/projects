import java.util.List;

/** Contract for everything the library can do (Interface). */
public interface LibraryOperations {
    void addBook(String title, String author, int copies) throws LibraryException;
    List<Book> getAllBooks() throws LibraryException;
    List<Book> searchBooks(String keyword) throws LibraryException;
    void updateBook(int bookId, String title, String author) throws LibraryException;
    void deleteBook(int bookId) throws LibraryException;

    int addMember(String name) throws LibraryException;
    Member getMember(int memberId) throws LibraryException;

    void issueBook(int bookId, int memberId) throws LibraryException;
    int returnBook(int bookId, int memberId) throws LibraryException;   // returns the fine
    List<String> getIssuedBooks(int memberId) throws LibraryException;
}
