package services;
import models.Customer;
import models.Reservation;
import models.Table;
import java.util.ArrayList;
import java.util.List;

/** Coordinates table reservations using table data loaded by FileService. */
public class ReservationService {
    private final FileService fileService;
    private final List<Table> tables;
    private final List<Reservation> reservations;

    public ReservationService() {
        fileService = new FileService();
        tables = fileService.loadTables();
        reservations = new ArrayList<>();
    }

    public List<Table> getTables() {
        return new ArrayList<>(tables);
    }

    public void reserveTable(Customer customer, Table table) {
        if (customer == null || table == null) {
            throw new IllegalArgumentException("Customer and table are required");
        }
        if (table.isOccupied() || !fileService.setTableOccupied(table.getTableNumber(), true)) {
            return;
        }

        table.setOccupied(true);
        for (Table storedTable : tables) {
            if (storedTable.getTableNumber() == table.getTableNumber()) {
                storedTable.setOccupied(true);
                break;
            }
        }
        reservations.add(new Reservation(customer, table));
    }

    public List<Reservation> getReservations() {
        return reservations;
    }
}