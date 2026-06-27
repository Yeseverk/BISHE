package com.bishe.platform.service;

import com.bishe.platform.common.AuditContext;
import com.bishe.platform.config.AppProperties;
import com.bishe.platform.common.ForbiddenException;
import com.bishe.platform.common.UnauthorizedException;
import com.bishe.platform.model.AdminUser;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AccessControlService {
    private final AppProperties properties;
    private final PlatformStore store;

    public AccessControlService(AppProperties properties, PlatformStore store) {
        this.properties = properties;
        this.store = store;
    }

    public AdminUser require(String token, String permission) {
        AdminUser user = resolve(token);
        List<String> permissions = safePermissions(user);
        if (!permissions.contains("*") && !permissions.contains(permission)) {
            throw new ForbiddenException("当前角色无权执行该操作：" + permission);
        }
        return user;
    }

    public AdminUser resolve(String token) {
        if (token == null || token.isBlank()) {
            throw new UnauthorizedException("管理员令牌无效");
        }
        String cleanToken = token.trim();
        String submittedHash = hashToken(cleanToken);

        // 按token_hash索引查询单条用户
        AdminUser user = store.readAdminUserByTokenHash(submittedHash);
        if (user == null) {
            // 首次启动或空库场景：尝试初始化bootstrap管理员
            tryBootstrapFirstAdmin(cleanToken, submittedHash);
            trySeedLocalDefaultUsers();
            // 重新查询
            user = store.readAdminUserByTokenHash(submittedHash);
            if (user == null) {
                throw new UnauthorizedException("管理员令牌无效");
            }
        }

        // 验证状态
        if (!"ACTIVE".equals(user.getStatus())) {
            throw new UnauthorizedException("管理员账户已停用");
        }

        // 绑定用户ID到审计上下文
        AuditContext.bind(user.getId());
        return user;
    }

    private synchronized void tryBootstrapFirstAdmin(String cleanToken, String tokenHash) {
        // 检查是否匹配配置的admin token
        String configuredToken = properties.getAdminToken();
        if (configuredToken == null || configuredToken.isBlank()) {
            return;
        }
        if (!constantEquals(cleanToken, configuredToken.trim())) {
            return;
        }
        // 确认token hash匹配
        if (!constantEquals(tokenHash, hashToken(configuredToken.trim()))) {
            return;
        }
        // 读取用户列表并初始化
        List<AdminUser> users = store.readAdminUsers();
        if (users == null) {
            users = new ArrayList<>();
        }
        boolean changed = ensureBootstrapAdmin(users);
        if (changed) {
            store.writeAdminUsers(users);
        }
    }

    public synchronized List<AdminUser> users() {
        List<AdminUser> users = store.readAdminUsers();
        boolean changed = false;
        if (users.isEmpty()) {
            users = new ArrayList<>();
        }
        changed = ensureDefaultUsers(users) || changed;
        changed = ensureBootstrapAdmin(users) || changed;
        changed = migrateTokenHashes(users) || changed;
        changed = ensureCurrentPermissions(users) || changed;
        if (changed) {
            store.writeAdminUsers(users);
        }
        users.sort(Comparator.comparing(AdminUser::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder())));
        return users;
    }

    public Map<String, Object> session(String token) {
        AdminUser user = resolve(token);
        user.setLastLoginAt(LocalDateTime.now());
        persistUser(user);
        return Map.of(
                "user", view(user),
                "roles", List.of(
                        Map.of("role", "SUPER_ADMIN", "name", "超级管理员", "scope", "全平台配置、财务、内容、权限"),
                        Map.of("role", "CUSTOMER_SERVICE", "name", "客服顾问", "scope", "线索跟进、售后工单、沟通记录"),
                        Map.of("role", "PROJECT_OWNER", "name", "项目负责人", "scope", "订单推进、交付登记、模板协作"),
                        Map.of("role", "DEVELOPER", "name", "开发执行", "scope", "需求单查看、交付资料登记"),
                        Map.of("role", "FINANCE", "name", "财务", "scope", "支付流水、退款审核")
                )
        );
    }

    public List<Map<String, Object>> userViews() {
        return users().stream().map(this::view).toList();
    }

    public Map<String, Object> view(AdminUser user) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", user.getId());
        view.put("name", user.getName());
        view.put("role", user.getRole());
        view.put("roleName", user.getRoleName());
        view.put("permissions", user.getPermissions());
        view.put("status", user.getStatus());
        view.put("lastLoginAt", user.getLastLoginAt());
        view.put("createdAt", user.getCreatedAt());
        return view;
    }

    private void persistUser(AdminUser user) {
        List<AdminUser> users = store.readAdminUsers();
        for (int index = 0; index < users.size(); index += 1) {
            if (users.get(index).getId().equals(user.getId())) {
                users.set(index, user);
                store.writeAdminUsers(users);
                return;
            }
        }
    }

    private boolean ensureDefaultUsers(List<AdminUser> users) {
        boolean changed = false;
        for (AdminUser defaultUser : defaultUsers()) {
            AdminUser existing = users.stream()
                    .filter(user -> defaultUser.getId().equals(user.getId()))
                    .findFirst()
                    .orElse(null);
            if (existing == null) {
                users.add(defaultUser);
                changed = true;
            } else if ((existing.getTokenHash() == null || existing.getTokenHash().isBlank())
                    && defaultUser.getTokenHash() != null
                    && !defaultUser.getTokenHash().isBlank()) {
                existing.setTokenHash(defaultUser.getTokenHash());
                changed = true;
            }
        }
        return changed;
    }

    private synchronized void trySeedLocalDefaultUsers() {
        List<AdminUser> users = store.readAdminUsers();
        if (users == null) {
            users = new ArrayList<>();
        }
        boolean changed = ensureDefaultUsers(users);
        changed = migrateTokenHashes(users) || changed;
        changed = ensureCurrentPermissions(users) || changed;
        if (changed) {
            store.writeAdminUsers(users);
        }
    }

    private boolean ensureBootstrapAdmin(List<AdminUser> users) {
        String adminToken = properties.getAdminToken();
        if (adminToken == null || adminToken.isBlank()) {
            return false;
        }
        String cleanToken = adminToken.trim();
        String tokenHash = hashToken(cleanToken);
        boolean tokenAlreadyWorks = users.stream().anyMatch(user -> tokenMatches(user, cleanToken, tokenHash));
        if (tokenAlreadyWorks) {
            return false;
        }
        AdminUser superUser = users.stream()
                .filter(user -> "USR-SUPER".equals(user.getId()) || "SUPER_ADMIN".equals(user.getRole()))
                .findFirst()
                .orElseGet(() -> {
                    AdminUser created = user("USR-SUPER", "主理人", "SUPER_ADMIN", "超级管理员", cleanToken, List.of("*"), 1);
                    users.add(created);
                    return created;
                });
        superUser.setTokenHash(tokenHash);
        superUser.setToken(null);
        superUser.setStatus("ACTIVE");
        return true;
    }

    private List<AdminUser> defaultUsers() {
        if (!localDemoUsersEnabled()) {
            return List.of();
        }
        return List.of(
                user("USR-SUPER", "主理人", "SUPER_ADMIN", "超级管理员", "demo-admin-token", List.of("*"), 1),
                user("USR-CS", "客服顾问", "CUSTOMER_SERVICE", "客服顾问", "demo-cs-token", permissionsForRole("CUSTOMER_SERVICE"), 2),
                user("USR-PM", "项目负责人", "PROJECT_OWNER", "项目负责人", "demo-pm-token", permissionsForRole("PROJECT_OWNER"), 3),
                user("USR-DEV", "开发执行", "DEVELOPER", "开发执行", "demo-dev-token", permissionsForRole("DEVELOPER"), 4),
                user("USR-FINANCE", "财务", "FINANCE", "财务", "demo-finance-token", permissionsForRole("FINANCE"), 5)
        );
    }

    private boolean localDemoUsersEnabled() {
        String configuredToken = properties.getAdminToken();
        return configuredToken == null
                || configuredToken.isBlank()
                || configuredToken.toLowerCase().contains("demo");
    }

    private AdminUser user(String id, String name, String role, String roleName, String token, List<String> permissions, int daysAgo) {
        AdminUser user = new AdminUser();
        user.setId(id);
        user.setName(name);
        user.setRole(role);
        user.setRoleName(roleName);
        user.setToken(token);
        user.setTokenHash(hashToken(token));
        user.setPermissions(permissions);
        user.setCreatedAt(LocalDateTime.now().minusDays(daysAgo));
        return user;
    }

    private boolean ensureCurrentPermissions(List<AdminUser> users) {
        boolean changed = false;
        for (AdminUser user : users) {
            changed = addMissing(user, permissionsForRole(user.getRole())) || changed;
        }
        return changed;
    }

    private List<String> permissionsForRole(String role) {
        if ("SUPER_ADMIN".equals(role)) {
            return List.of("*");
        }
        if ("CUSTOMER_SERVICE".equals(role)) {
            return List.of(
                    "lead:read", "lead:write",
                    "quote:read", "quote:write",
                    "order:read",
                    "ticket:read", "ticket:write",
                    "analytics:read",
                    "content:read", "style:read", "catalog:read",
                    "notification:read", "notification:write"
            );
        }
        if ("PROJECT_OWNER".equals(role)) {
            return List.of(
                    "lead:read",
                    "quote:read",
                    "order:read", "order:write",
                    "deliverable:read", "deliverable:write",
                    "template:read",
                    "ticket:read", "ticket:write",
                    "analytics:read",
                    "style:read", "catalog:read",
                    "notification:read", "notification:write"
            );
        }
        if ("DEVELOPER".equals(role)) {
            return List.of(
                    "lead:read",
                    "order:read",
                    "deliverable:read", "deliverable:write",
                    "template:read",
                    "ticket:read",
                    "style:read", "catalog:read"
            );
        }
        if ("FINANCE".equals(role)) {
            return List.of(
                    "lead:read",
                    "quote:read",
                    "order:read",
                    "payment:read", "payment:write",
                    "refund:read", "refund:write",
                    "analytics:read",
                    "notification:read", "notification:write"
            );
        }
        return List.of();
    }

    private boolean addMissing(AdminUser user, List<String> permissions) {
        List<String> current = new ArrayList<>(safePermissions(user));
        boolean changed = false;
        for (String permission : permissions) {
            if (!current.contains(permission)) {
                current.add(permission);
                changed = true;
            }
        }
        if (changed) {
            user.setPermissions(current);
        }
        return changed;
    }

    private boolean migrateTokenHashes(List<AdminUser> users) {
        boolean changed = false;
        for (AdminUser user : users) {
            if ((user.getTokenHash() == null || user.getTokenHash().isBlank()) && user.getToken() != null && !user.getToken().isBlank()) {
                user.setTokenHash(hashToken(user.getToken().trim()));
                changed = true;
            }
            if (user.getToken() != null) {
                user.setToken(null);
                changed = true;
            }
        }
        return changed;
    }

    private boolean tokenMatches(AdminUser user, String rawToken, String submittedHash) {
        if (user.getTokenHash() != null && !user.getTokenHash().isBlank()) {
            return constantEquals(user.getTokenHash(), submittedHash);
        }
        if (user.getToken() != null && !user.getToken().isBlank()) {
            return constantEquals(user.getToken(), rawToken);
        }
        return false;
    }

    private List<String> safePermissions(AdminUser user) {
        return user.getPermissions() == null ? List.of() : user.getPermissions();
    }

    private String hashToken(String token) {
        if (token == null || token.isBlank()) {
            return "";
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(token.trim().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("当前运行环境不支持 SHA-256", exception);
        }
    }

    private boolean constantEquals(String first, String second) {
        if (first == null || second == null) {
            return false;
        }
        return MessageDigest.isEqual(first.getBytes(StandardCharsets.UTF_8), second.getBytes(StandardCharsets.UTF_8));
    }
}
