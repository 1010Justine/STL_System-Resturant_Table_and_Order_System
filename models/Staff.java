package models;
import abstracts.Person;
/** Stores employee identity and account credentials. */
public class Staff extends Person {
    private String username;
    private String password;

    public Staff(String name, String id, String username, String password) {
        super(name, id);
        this.username = username;
        this.password = password;
    }
    
    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    @Override
    public String getRole() {
        return "Staff";
    }
}