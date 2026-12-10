package org.example.mytunes;

public class UgyldigFilException extends Exception {

    public UgyldigFilException (String message) {
        super(message); //Refere til super klassen Exception. Det bruges i visFejl metoden i Controlleren.
    }
}