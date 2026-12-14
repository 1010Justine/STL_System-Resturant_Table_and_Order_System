package interfaces;
/** Defines the basic create, read, and update operations for managed records. */
public interface Manageable {
    void addRecord(Object obj);
    void viewRecords();
    void updateRecord(Object obj);
}