public class Book {
    private final int id;
    private String title;
    private String author;
    private int totalCopies;
    private int availableCopies;

    public Book(int id, String title, String author, int totalCopies, int availableCopies) {
        this.id = id;
        this.title = title;
        this.author = author;
        this.totalCopies = totalCopies;
        this.availableCopies = availableCopies;
    }

    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getAuthor() { return author; }
    public int getTotalCopies() { return totalCopies; }
    public int getAvailableCopies() { return availableCopies; }

    @Override
    public String toString() {
        return String.format("[%d] %-30s %-22s available: %d/%d",
                id, title, author, availableCopies, totalCopies);
    }
}
