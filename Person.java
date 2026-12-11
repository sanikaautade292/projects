/** Base class for everyone who uses the library (Inheritance + Encapsulation). */
public abstract class Person {
    private final int id;
    private final String name;

    protected Person(int id, String name) {
        this.id = id;
        this.name = name;
    }

    public int getId() { return id; }
    public String getName() { return name; }

    /** Each subclass describes its own role (Polymorphism). */
    public abstract String getRole();

    @Override
    public String toString() {
        return getRole() + " #" + id + " - " + name;
    }
}
