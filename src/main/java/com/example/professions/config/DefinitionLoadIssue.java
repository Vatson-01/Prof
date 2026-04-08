package com.example.professions.config;

public class DefinitionLoadIssue {
    private final String source;
    private final String message;

    public DefinitionLoadIssue(String source, String message) {
        this.source = source;
        this.message = message;
    }

    public String getSource() {
        return this.source;
    }

    public String getMessage() {
        return this.message;
    }

    @Override
    public String toString() {
        return "[" + this.source + "] " + this.message;
    }
}