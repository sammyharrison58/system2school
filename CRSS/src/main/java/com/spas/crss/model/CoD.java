package com.spas.crss.model;

import com.spas.crss.security.PasswordHasher;

public class CoD {
    private String codId;
    private String name;
    private String email;
    private String passwordHash;
    private String department;

    public CoD(String codId, String name, String email, String password, String department) {
        this(codId, name, email, password, department, false);
    }

    private CoD(String codId, String name, String email, String passwordHash,
                String department, boolean passwordIsHashed) {
        this.codId = codId;
        this.name = name;
        this.email = email;
        this.passwordHash = passwordIsHashed ? passwordHash : PasswordHasher.hash(passwordHash);
        this.department = department;
    }

    public static CoD fromStoredPasswordHash(String codId, String name, String email,
                                             String passwordHash, String department) {
        return new CoD(codId, name, email, passwordHash, department, true);
    }

    public String getCodId() { return codId; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public String getDepartment() { return department; }

    public boolean matchesPassword(String password) { return PasswordHasher.matches(password, passwordHash); }
    public void restorePasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    @Override
    public String toString() {
        return codId + " - " + name + " (CoD, " + department + ")";
    }
}
