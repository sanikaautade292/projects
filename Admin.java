public class Admin extends Person {
    public Admin(String name) { super(0, name); }

    @Override
    public String getRole() { return "Admin"; }
}
