package com.grupo6.trabajodssd.backend.auth;

import java.util.Map;

public class BonitaUserConnection {
    private static final Map<String, Credentials> ACCOUNTS = Map.of(
            "ong", new Credentials("carlos.ong", "1234"),
            "coo", new Credentials("john.coord", "1234"),
            "mun", new Credentials("lucas.op", "1234"),
            "admin", new Credentials("juana.direc", "1234")
    );

    private BonitaUserConnection() {
    }

    public static Credentials getBonitaUser(String emailDomain) {
        Credentials credentials = ACCOUNTS.get(emailDomain);
        if (credentials == null) {
            throw new IllegalArgumentException("El dominio no tiene una cuenta Bonita asociada.");
        }
        return credentials;
    }

    public record Credentials(String username, String password) {
    }
}
