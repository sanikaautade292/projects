import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/** All database (CRUD) operations, written with JDBC PreparedStatements. */
public class LibraryDAO implements LibraryOperations {
    public static final int LOAN_DAYS = 14;
    public static final int FINE_PER_DAY = 2;   // rupees per late day

    private Book mapBook(ResultSet rs) throws SQLException {
        return new Book(rs.getInt("id"), rs.getString("title"), rs.getString("author"),
                rs.getInt("total_copies"), rs.getInt("available_copies"));
    }

    // ---------- Books: Create / Read / Update / Delete ----------

    @Override
    public void addBook(String title, String author, int copies) throws LibraryException {
        if (copies <= 0) throw new LibraryException("Copies must be at least 1.");
        String sql = "INSERT INTO books (title, author, total_copies, available_copies) VALUES (?, ?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, title);
            ps.setString(2, author);
            ps.setInt(3, copies);
            ps.setInt(4, copies);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new LibraryException("Could not add book: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Book> getAllBooks() throws LibraryException {
        return runBookQuery("SELECT * FROM books ORDER BY id", null);
    }

    @Override
    public List<Book> searchBooks(String keyword) throws LibraryException {
        return runBookQuery("SELECT * FROM books WHERE title LIKE ? OR author LIKE ? ORDER BY id", keyword);
    }

    private List<Book> runBookQuery(String sql, String keyword) throws LibraryException {
        List<Book> books = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            if (keyword != null) {
                ps.setString(1, "%" + keyword + "%");
                ps.setString(2, "%" + keyword + "%");
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) books.add(mapBook(rs));
            }
        } catch (SQLException e) {
            throw new LibraryException("Could not read books: " + e.getMessage(), e);
        }
        return books;
    }

    @Override
    public void updateBook(int bookId, String title, String author) throws LibraryException {
        String sql = "UPDATE books SET title = ?, author = ? WHERE id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, title);
            ps.setString(2, author);
            ps.setInt(3, bookId);
            if (ps.executeUpdate() == 0) throw new LibraryException("No book found with ID " + bookId);
        } catch (SQLException e) {
            throw new LibraryException("Could not update book: " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteBook(int bookId) throws LibraryException {
        String sql = "DELETE FROM books WHERE id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, bookId);
            if (ps.executeUpdate() == 0) throw new LibraryException("No book found with ID " + bookId);
        } catch (SQLException e) {
            throw new LibraryException(
                    "Could not delete book (it may have issue records): " + e.getMessage(), e);
        }
    }

    // ---------- Members ----------

    @Override
    public int addMember(String name) throws LibraryException {
        String sql = "INSERT INTO members (name) VALUES (?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
            throw new LibraryException("Member was added but no ID was returned.");
        } catch (SQLException e) {
            throw new LibraryException("Could not add member: " + e.getMessage(), e);
        }
    }

    @Override
    public Member getMember(int memberId) throws LibraryException {
        String sql = "SELECT * FROM members WHERE id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return new Member(rs.getInt("id"), rs.getString("name"));
            }
            throw new LibraryException("No member found with ID " + memberId);
        } catch (SQLException e) {
            throw new LibraryException("Could not read member: " + e.getMessage(), e);
        }
    }

    // ---------- Issue / Return (uses a transaction) ----------

    @Override
    public void issueBook(int bookId, int memberId) throws LibraryException {
        getMember(memberId);   // throws if the member does not exist
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                int available;
                try (PreparedStatement ps = con.prepareStatement(
                        "SELECT available_copies FROM books WHERE id = ? FOR UPDATE")) {
                    ps.setInt(1, bookId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new LibraryException("No book found with ID " + bookId);
                        available = rs.getInt(1);
                    }
                }
                if (available <= 0) throw new LibraryException("No copies available right now.");

                try (PreparedStatement ps = con.prepareStatement(
                        "SELECT COUNT(*) FROM issues WHERE book_id = ? AND member_id = ? AND return_date IS NULL")) {
                    ps.setInt(1, bookId);
                    ps.setInt(2, memberId);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        if (rs.getInt(1) > 0) throw new LibraryException("This member already has this book.");
                    }
                }

                LocalDate today = LocalDate.now();
                try (PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO issues (book_id, member_id, issue_date, due_date) VALUES (?, ?, ?, ?)")) {
                    ps.setInt(1, bookId);
                    ps.setInt(2, memberId);
                    ps.setDate(3, Date.valueOf(today));
                    ps.setDate(4, Date.valueOf(today.plusDays(LOAN_DAYS)));
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE books SET available_copies = available_copies - 1 WHERE id = ?")) {
                    ps.setInt(1, bookId);
                    ps.executeUpdate();
                }
                con.commit();
            } catch (SQLException | LibraryException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new LibraryException("Could not issue book: " + e.getMessage(), e);
        }
    }

    @Override
    public int returnBook(int bookId, int memberId) throws LibraryException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                int issueId;
                LocalDate dueDate;
                try (PreparedStatement ps = con.prepareStatement(
                        "SELECT id, due_date FROM issues WHERE book_id = ? AND member_id = ? AND return_date IS NULL")) {
                    ps.setInt(1, bookId);
                    ps.setInt(2, memberId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new LibraryException("No active issue found for this book and member.");
                        issueId = rs.getInt("id");
                        dueDate = rs.getDate("due_date").toLocalDate();
                    }
                }

                LocalDate today = LocalDate.now();
                long lateDays = Math.max(0, ChronoUnit.DAYS.between(dueDate, today));
                int fine = (int) lateDays * FINE_PER_DAY;

                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE issues SET return_date = ?, fine = ? WHERE id = ?")) {
                    ps.setDate(1, Date.valueOf(today));
                    ps.setInt(2, fine);
                    ps.setInt(3, issueId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE books SET available_copies = available_copies + 1 WHERE id = ?")) {
                    ps.setInt(1, bookId);
                    ps.executeUpdate();
                }
                con.commit();
                return fine;
            } catch (SQLException | LibraryException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new LibraryException("Could not return book: " + e.getMessage(), e);
        }
    }

    @Override
    public List<String> getIssuedBooks(int memberId) throws LibraryException {
        List<String> rows = new ArrayList<>();
        String sql = "SELECT b.id, b.title, i.due_date FROM issues i JOIN books b ON b.id = i.book_id "
                   + "WHERE i.member_id = ? AND i.return_date IS NULL ORDER BY i.due_date";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add("[" + rs.getInt("id") + "] " + rs.getString("title")
                            + "  (due " + rs.getDate("due_date") + ")");
                }
            }
        } catch (SQLException e) {
            throw new LibraryException("Could not read issued books: " + e.getMessage(), e);
        }
        return rows;
    }
}
