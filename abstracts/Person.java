package abstracts;
/** Provides the shared identity fields and role contract for people in the system. */
public abstract class Person {
    protected String name;
    protected String id;
    
    public Person(String name, String id) {
        this.name = name;
        this.id = id;
    }

    public String getName() { 
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getId() {
        return id;
    }

    public String getID() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }
    
    public abstract String getRole();
}