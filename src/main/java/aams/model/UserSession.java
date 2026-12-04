package aams.model;

public record UserSession(int userId, String username, String roleName, Integer studentId, Integer staffId) {}