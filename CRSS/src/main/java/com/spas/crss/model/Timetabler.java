package com.spas.crss.model;

import com.spas.crss.security.PasswordHasher;

public class Timetabler {
    private final String timetablerId;
    private final String name;
    private final String email;
    private String passwordHash;
    private boolean passwordChanged;

    public Timetabler(String timetablerId, String name, String email, String password) {
        this(timetablerId, name, email, PasswordHasher.hash(password), false);
    }

    private Timetabler(String timetablerId, String name, String email,
                       String passwordHash, boolean passwordChanged) {
        this.timetablerId = timetablerId;
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
        this.passwordChanged = passwordChanged;
    }

    public static Timetabler fromStoredPasswordHash(String timetablerId, String name, String email,
                                                    String passwordHash, boolean passwordChanged) {
        return new Timetabler(timetablerId, name, email, passwordHash, passwordChanged);
    }

    public String getTimetablerId() { return timetablerId; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public boolean isPasswordChanged() { return passwordChanged; }

    public boolean matchesPassword(String password) {
        return PasswordHasher.matches(password, passwordHash);
    }

    public void restorePasswordHash(String passwordHash, boolean passwordChanged) {
        this.passwordHash = passwordHash;
        this.passwordChanged = passwordChanged;
    }

    @Override
    public String toString() {
        return timetablerId + " - " + name + " (Timetabler)";
    }
}
