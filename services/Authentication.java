package services;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import models.Staff;

/** Loads employee accounts, checks logins, and manages manager-authorized accounts. */
public class Authentication {
    private final List<Staff> staffAccounts;
    private final FileService fileService;

    public Authentication() {
        this.fileService = new FileService();
        this.staffAccounts = new ArrayList<>(fileService.loadAccounts());
    }

    public void addStaff(Staff staff) {
        validateStaff(staff);
        for (Staff existing : staffAccounts) {
            if (existing.getId().equals(staff.getId())
                    || existing.getUsername().equals(staff.getUsername())) {
                throw new IllegalArgumentException("Staff ID and username must be unique");
            }
        }
        staffAccounts.add(staff);
        try {
            fileService.saveAccounts(staffAccounts);
        } catch (RuntimeException e) {
            staffAccounts.remove(staffAccounts.size() - 1);
            throw e;
        }
    }

    public boolean hasManagerPassword() {
        return fileService.hasManagerPassword();
    }

    public void reloadStaffAccounts() {
        List<Staff> loadedAccounts = fileService.loadAccounts();
        staffAccounts.clear();
        staffAccounts.addAll(loadedAccounts);
    }

    public void setManagerPassword(char[] password) {
        fileService.saveManagerPassword(password);
    }

    public boolean validateManagerPassword(char[] password) {
        return fileService.verifyManagerPassword(password);
    }

    public boolean validateLogin(String username, String password) {
        if (username == null || username.trim().isEmpty()
                || password == null || password.isEmpty()) {
            return false;
        }
        for (Staff staff : staffAccounts) {
            if (staff.getUsername().equals(username) && staff.getPassword().equals(password)) {
                return true;
            }
        }

        return false;
    }

    public boolean validateLogin(String username, char[] password) {
        if (username == null || username.trim().isEmpty()
                || password == null || password.length == 0) {
            return false;
        }
        for (Staff staff : staffAccounts) {
            if (staff.getUsername().equals(username)
                    && Arrays.equals(staff.getPassword().toCharArray(), password)) {
                return true;
            }
        }
        return false;
    }

    public void updateStaffPassword(String username, char[] password) {
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("Username and new password are required");
        }
        validatePassword(password);

        for (int i = 0; i < staffAccounts.size(); i++) {
            Staff existing = staffAccounts.get(i);
            if (existing.getUsername().equals(username)) {
                Staff updated = new Staff(
                        existing.getName(),
                        existing.getId(),
                        existing.getUsername(),
                        new String(password)
                );
                staffAccounts.set(i, updated);
                try {
                    fileService.saveAccounts(staffAccounts);
                } catch (RuntimeException e) {
                    staffAccounts.set(i, existing);
                    throw e;
                }
                return;
            }
        }

        throw new IllegalArgumentException("Employee account was not found");
    }

    /** Removes an employee account by ID. At least one account must always remain. */
    public void removeStaff(String id) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Employee ID is required");
        }
        for (int i = 0; i < staffAccounts.size(); i++) {
            Staff existing = staffAccounts.get(i);
            if (existing.getId().equals(id)) {
                if (staffAccounts.size() <= 1) {
                    throw new IllegalArgumentException(
                            "At least one employee account must remain so someone can sign in");
                }
                staffAccounts.remove(i);
                try {
                    fileService.saveAccounts(staffAccounts);
                } catch (RuntimeException e) {
                    staffAccounts.add(i, existing);
                    throw e;
                }
                return;
            }
        }
        throw new IllegalArgumentException("Employee account was not found");
    }

    public Staff getStaff(String username) {
        if (username == null || username.trim().isEmpty()) {
            return null;
        }
        for (Staff staff : staffAccounts) {
            if (staff.getUsername().equals(username)) {
                return copyStaff(staff);
            }
        }

        return null;
    }

    public List<Staff> getStaffAccounts() {
        List<Staff> copies = new ArrayList<>(staffAccounts.size());
        for (Staff staff : staffAccounts) {
            copies.add(copyStaff(staff));
        }
        return copies;
    }

    private void validateStaff(Staff staff) {
        if (staff == null) {
            throw new IllegalArgumentException("Staff member cannot be null");
        }
        validateAccountField(staff.getId(), "Staff ID");
        validateAccountField(staff.getName(), "Staff name");
        validateAccountField(staff.getUsername(), "Username");
        validateAccountField(staff.getPassword(), "Password");
    }

    private void validateAccountField(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " is required");
        }
        if (value.contains("|") || value.contains("\n") || value.contains("\r")) {
            throw new IllegalArgumentException(fieldName + " cannot contain file delimiters");
        }
    }

    private void validatePassword(char[] password) {
        if (password == null || password.length == 0) {
            throw new IllegalArgumentException("A new password is required");
        }
        boolean hasNonWhitespace = false;
        for (char character : password) {
            if (character == '|' || character == '\n' || character == '\r') {
                throw new IllegalArgumentException("Password cannot contain file delimiters");
            }
            if (!Character.isWhitespace(character)) {
                hasNonWhitespace = true;
            }
        }
        if (!hasNonWhitespace) {
            throw new IllegalArgumentException("Password cannot contain only whitespace");
        }
    }

    private Staff copyStaff(Staff staff) {
        return new Staff(staff.getName(), staff.getId(), staff.getUsername(), staff.getPassword());
    }
}