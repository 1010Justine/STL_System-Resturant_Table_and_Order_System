package services;
import interfaces.Manageable;
import models.FoodItem;
import java.util.List;

/** Applies menu operations while FileService handles menu persistence. */
public class MenuService implements Manageable {
    private final FileService fileService;

    public MenuService() {
        this.fileService = new FileService();
    }

    @Override
    public void addRecord(Object obj) {
        if (!(obj instanceof FoodItem)) {
            throw new IllegalArgumentException("Only FoodItem records can be added to the menu");
        }
        addMenuItem((FoodItem) obj);
    }

    public void addMenuItem(FoodItem item) {
        fileService.add(item);
    }

    @Override
    public void viewRecords() {
        for (FoodItem item : fileService.getAll()) {
            System.out.println(item.getName() + " - " + item.getPrice());
        }
    }

    @Override
    public void updateRecord(Object obj) {
        if (!(obj instanceof FoodItem)) {
            throw new IllegalArgumentException("Only FoodItem records can be updated in the menu");
        }
        if (!fileService.update((FoodItem) obj)) {
            throw new IllegalArgumentException("Menu item was not found");
        }
    }

    public boolean deleteMenuItem(int id) {
        return fileService.delete(id);
    }

    public List<FoodItem> getMenu() {
        return fileService.getAll();
    }
}