package aams.model;

public record Session(int userId, String username, String role, Integer studentId, Integer staffId) {}