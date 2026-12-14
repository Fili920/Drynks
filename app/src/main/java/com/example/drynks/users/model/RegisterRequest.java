package com.example.drynks.users.model;

public class RegisterRequest {
    public String username;
    public String password;
    public String birthDate;
    public String description;

    public RegisterRequest(String username, String password, String birthDate, String description) {
        this.username = username;
        this.password = password;
        this.birthDate = birthDate;
        this.description = description;
    }
}
