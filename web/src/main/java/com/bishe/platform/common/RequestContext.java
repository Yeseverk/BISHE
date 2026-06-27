package com.bishe.platform.common;

import java.security.SecureRandom;

/**
 * 请求上下文，用于传递当前请求的用户信息和请求ID
 */
public class RequestContext {
    private static final int MAX_REQUEST_ID_LENGTH = 64;
    private static final String SAFE_REQUEST_ID = "^[A-Za-z0-9._-]{1,64}$";
    private static final String REQUEST_ID_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final ThreadLocal<String> requestId = new ThreadLocal<>();
    private static final ThreadLocal<String> currentAdminId = new ThreadLocal<>();
    private static final ThreadLocal<String> currentStudentId = new ThreadLocal<>();

    /**
     * 绑定请求ID（如果为空则生成新的）
     */
    public static String bind(String id) {
        String finalId = sanitizeRequestId(id);
        requestId.set(finalId);
        return finalId;
    }

    /**
     * 获取当前请求ID
     */
    public static String currentRequestId() {
        String id = requestId.get();
        return (id == null || id.isBlank()) ? "unknown" : id;
    }

    /**
     * 设置当前管理员ID
     */
    public static void setCurrentAdminId(String adminId) {
        currentAdminId.set(adminId);
    }

    /**
     * 获取当前管理员ID
     */
    public static String getCurrentAdminId() {
        return currentAdminId.get();
    }

    /**
     * 设置当前学生ID
     */
    public static void setCurrentStudentId(String studentId) {
        currentStudentId.set(studentId);
    }

    /**
     * 获取当前学生ID
     */
    public static String getCurrentStudentId() {
        return currentStudentId.get();
    }

    /**
     * 获取当前操作者ID（优先管理员，其次学生）
     */
    public static String getCurrentOperatorId() {
        String adminId = getCurrentAdminId();
        if (adminId != null && !adminId.isBlank()) {
            return adminId;
        }
        String studentId = getCurrentStudentId();
        if (studentId != null && !studentId.isBlank()) {
            return studentId;
        }
        return "system";
    }

    /**
     * 清理当前线程的上下文
     */
    public static void clear() {
        requestId.remove();
        currentAdminId.remove();
        currentStudentId.remove();
    }

    private static String sanitizeRequestId(String id) {
        if (id == null || id.isBlank()) {
            return newRequestId();
        }
        String trimmed = id.trim();
        if (trimmed.length() > MAX_REQUEST_ID_LENGTH || !trimmed.matches(SAFE_REQUEST_ID)) {
            return newRequestId();
        }
        return trimmed;
    }

    private static String newRequestId() {
        StringBuilder builder = new StringBuilder("REQ-");
        for (int index = 0; index < 12; index += 1) {
            builder.append(REQUEST_ID_ALPHABET.charAt(RANDOM.nextInt(REQUEST_ID_ALPHABET.length())));
        }
        return builder.toString();
    }
}
