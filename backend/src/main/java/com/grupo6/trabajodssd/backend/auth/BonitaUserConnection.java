package com.grupo6.trabajodssd.backend.auth;

public class BonitaUserConnection {
    public static String[] getBonitaUser(String emailDomain) {
        String[] bonitaUserData = new String[2];

        switch (emailDomain) {
            case "ong":
                bonitaUserData[0] = "carlos.ong";
                bonitaUserData[1] = "1234";
                break;
            case "coo":
                bonitaUserData[0] = "john.coord";
                bonitaUserData[1] = "1234";
                break;
            case "mun":
                bonitaUserData[0] = "lucas.op";
                bonitaUserData[1] = "1234";
                break;
            case "admin":
                bonitaUserData[0] = "juana.direc";
                bonitaUserData[1] = "1234";
                break;
            default:
                bonitaUserData[0] = "juana.direc";
                bonitaUserData[1] = "1234";
        }

        return bonitaUserData;
    }
}
