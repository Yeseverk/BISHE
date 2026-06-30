package com.bishe.platform.service;

import com.bishe.platform.common.FieldEncryption;
import com.bishe.platform.common.OptimisticLockException;
import com.bishe.platform.config.AppProperties;
import com.bishe.platform.model.AfterSalesTicket;
import com.bishe.platform.model.AdminUser;
import com.bishe.platform.model.BackupSnapshot;
import com.bishe.platform.model.ContentBlock;
import com.bishe.platform.model.DeliverableFile;
import com.bishe.platform.model.Lead;
import com.bishe.platform.model.LeadStatus;
import com.bishe.platform.model.NotificationItem;
import com.bishe.platform.model.OperationLog;
import com.bishe.platform.model.OrderStatus;
import com.bishe.platform.model.Payment;
import com.bishe.platform.model.PaymentStatus;
import com.bishe.platform.model.ProjectTemplate;
import com.bishe.platform.model.Quote;
import com.bishe.platform.model.QuoteRule;
import com.bishe.platform.model.Refund;
import com.bishe.platform.model.SchoolRequirement;
import com.bishe.platform.model.ServiceOrder;
import com.bishe.platform.model.ServicePackage;
import com.bishe.platform.model.StylePreset;
import com.bishe.platform.model.StudentAccount;
import com.bishe.platform.model.TrafficEvent;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

@Component
@Primary
@ConditionalOnProperty(prefix = "app", name = "persistence-mode", havingValue = "jdbc")
public class JdbcPlatformStore implements PlatformStore {
    private final AppProperties properties;
    private final DataSource dataSource;
    private final FieldEncryption fieldEncryption;
    private final ThreadLocal<Connection> transactionConnection = new ThreadLocal<>();

    public JdbcPlatformStore(AppProperties properties, DataSource dataSource) {
        this.properties = properties;
        this.dataSource = dataSource;
        // 字段加密配置（生产环境必须配置，由ProductionConfigValidator强制检查）
        String encryptionKey = properties.getFieldEncryptionKey();
        this.fieldEncryption = (encryptionKey == null || encryptionKey.isBlank())
            ? null
            : new FieldEncryption(encryptionKey);
    }

    private byte[] encryptContact(String contact) {
        if (contact == null || contact.isBlank()) {
            return null;
        }
        if (fieldEncryption == null) {
            // 降级模式：返回明文UTF-8（仅开发环境）
            return contact.getBytes(StandardCharsets.UTF_8);
        }
        // 生产模式：AES加密
        String encrypted = fieldEncryption.encrypt(contact);
        return encrypted.getBytes(StandardCharsets.UTF_8);
    }

    private String decryptContact(byte[] encryptedBytes) {
        if (encryptedBytes == null) {
            return "";
        }
        String encrypted = new String(encryptedBytes, StandardCharsets.UTF_8);
        if (fieldEncryption == null) {
            // 降级模式：直接返回（开发环境）
            return encrypted;
        }
        // 生产模式：AES解密
        return fieldEncryption.decrypt(encrypted);
    }

    @Override
    public <T> T inTransaction(Supplier<T> supplier) {
        Connection existing = transactionConnection.get();
        if (existing != null) {
            return supplier.get();
        }
        try (Connection connection = connection()) {
            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            transactionConnection.set(connection);
            try {
                T result = supplier.get();
                connection.commit();
                return result;
            } catch (RuntimeException | Error exception) {
                rollbackQuietly(connection);
                throw exception;
            } finally {
                transactionConnection.remove();
                connection.setAutoCommit(originalAutoCommit);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("MySQL 事务执行失败", exception);
        }
    }

    @Override
    public List<AdminUser> readAdminUsers() {
        return withConnection(connection -> {
            List<AdminUser> users = new ArrayList<>();
            String sql = """
                    SELECT u.id, u.name, u.token_hash, u.status, u.last_login_at, u.created_at,
                           r.code AS role_code, r.name AS role_name
                    FROM admin_users u
                    JOIN admin_roles r ON r.id = u.role_id
                    ORDER BY u.created_at
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    AdminUser user = new AdminUser();
                    user.setId(rows.getString("id"));
                    user.setName(rows.getString("name"));
                    user.setRole(rows.getString("role_code"));
                    user.setRoleName(rows.getString("role_name"));
                    user.setTokenHash(rows.getString("token_hash"));
                    user.setStatus(rows.getString("status"));
                    user.setLastLoginAt(localDateTime(rows.getTimestamp("last_login_at")));
                    user.setCreatedAt(localDateTime(rows.getTimestamp("created_at")));
                    user.setPermissions(readPermissions(connection, user.getRole()));
                    users.add(user);
                }
            }
            return users;
        });
    }

    @Override
    public AdminUser readAdminUserByTokenHash(String tokenHash) {
        if (tokenHash == null || tokenHash.isBlank()) {
            return null;
        }
        return withConnection(connection -> {
            String sql = """
                    SELECT u.id, u.name, u.token_hash, u.status, u.last_login_at, u.created_at,
                           r.code AS role_code, r.name AS role_name
                    FROM admin_users u
                    JOIN admin_roles r ON r.id = u.role_id
                    WHERE u.token_hash = ?
                    LIMIT 1
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, tokenHash);
                try (ResultSet rows = statement.executeQuery()) {
                    if (rows.next()) {
                        AdminUser user = new AdminUser();
                        user.setId(rows.getString("id"));
                        user.setName(rows.getString("name"));
                        user.setRole(rows.getString("role_code"));
                        user.setRoleName(rows.getString("role_name"));
                        user.setTokenHash(rows.getString("token_hash"));
                        user.setStatus(rows.getString("status"));
                        user.setLastLoginAt(localDateTime(rows.getTimestamp("last_login_at")));
                        user.setCreatedAt(localDateTime(rows.getTimestamp("created_at")));
                        user.setPermissions(readPermissions(connection, user.getRole()));
                        return user;
                    }
                }
            }
            return null;
        });
    }

    @Override
    public void writeAdminUsers(List<AdminUser> users) {
        withConnection(connection -> {
            for (AdminUser user : safeList(users)) {
                String role = defaultText(user.getRole(), "CUSTOMER_SERVICE");
                String roleId = roleId(role);
                upsertRole(connection, roleId, role, defaultText(user.getRoleName(), role));
                upsertRolePermissions(connection, roleId, safeList(user.getPermissions()));

                String sql = """
                        INSERT INTO admin_users (id, name, role_id, token_hash, status, last_login_at, created_at)
                        VALUES (?, ?, ?, ?, ?, ?, ?)
                        ON DUPLICATE KEY UPDATE
                          name = VALUES(name),
                          role_id = VALUES(role_id),
                          token_hash = VALUES(token_hash),
                          status = VALUES(status),
                          last_login_at = VALUES(last_login_at)
                        """;
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    String tokenHash = defaultText(user.getTokenHash(), "");
                    if (tokenHash.isBlank() && user.getToken() != null && !user.getToken().isBlank()) {
                        tokenHash = sha256(user.getToken().trim());
                        user.setTokenHash(tokenHash);
                    }
                    statement.setString(1, user.getId());
                    statement.setString(2, defaultText(user.getName(), "管理员"));
                    statement.setString(3, roleId);

                    // token_hash: 空值写NULL，非空值写hash
                    if (tokenHash.isBlank()) {
                        statement.setNull(4, java.sql.Types.VARCHAR);
                    } else {
                        statement.setString(4, tokenHash);
                    }

                    statement.setString(5, defaultText(user.getStatus(), "ACTIVE"));
                    statement.setTimestamp(6, timestamp(user.getLastLoginAt()));
                    statement.setTimestamp(7, timestamp(defaultTime(user.getCreatedAt())));
                    statement.executeUpdate();
                }
            }
            return null;
        });
    }

    @Override
    public List<Lead> readLeads() {
        return withConnection(connection -> {
            List<Lead> leads = new ArrayList<>();
            String sql = """
                    SELECT id, title, summary, project_type, visual_style, tech_stack, deadline,
                           budget_intent, school_requirement, contact_masked, contact_encrypted,
                           complexity, quality_score, quality_level, status, owner_admin_id,
                           created_at, updated_at, version
                    FROM leads
                    ORDER BY created_at DESC
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    Lead lead = new Lead();
                    lead.setId(rows.getString("id"));
                    lead.setTitle(rows.getString("title"));
                    lead.setSummary(rows.getString("summary"));
                    lead.setProjectType(rows.getString("project_type"));
                    lead.setVisualStyle(rows.getString("visual_style"));
                    lead.setTechStack(rows.getString("tech_stack"));
                    lead.setDeadline(rows.getString("deadline"));
                    lead.setBudgetIntent(rows.getString("budget_intent"));
                    lead.setSchoolRequirement(rows.getString("school_requirement"));
                    lead.setContact(rawOrMasked(rows.getBytes("contact_encrypted"), rows.getString("contact_masked")));
                    lead.setComplexity(rows.getString("complexity"));
                    lead.setQualityScore(rows.getInt("quality_score"));
                    lead.setQualityLevel(rows.getString("quality_level"));
                    lead.setStatus(leadStatus(rows.getString("status")));
                    lead.setOwner(rows.getString("owner_admin_id"));
                    lead.setCreatedAt(localDateTime(rows.getTimestamp("created_at")));
                    lead.setUpdatedAt(localDateTime(rows.getTimestamp("updated_at")));
                    lead.setVersion(rows.getLong("version"));
                    lead.setModules(readLeadItems(connection, "lead_modules", "module_name", lead.getId()));
                    lead.setDeliverables(readLeadItems(connection, "lead_deliverables", "deliverable_name", lead.getId()));
                    lead.setRiskTags(readLeadItems(connection, "lead_risk_tags", "tag_name", lead.getId()));
                    lead.setCommunicationLogs(readLeadLogs(connection, lead.getId()));
                    lead.setInternalWorkOrder(readInternalWorkOrder(connection, lead.getId()));
                    leads.add(lead);
                }
            }
            return leads;
        });
    }

    @Override
    public void writeLeads(List<Lead> leads) {
        withConnection(connection -> {
            for (Lead lead : safeList(leads)) {
                String contact = defaultText(lead.getContact(), "");
                String sql = """
                        INSERT INTO leads (
                          id, title, summary, project_type, visual_style, tech_stack, deadline,
                          budget_intent, school_requirement, contact_hash, contact_masked, contact_encrypted,
                          complexity, quality_score, quality_level, status, owner_admin_id, created_at, updated_at, version
                        )
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        ON DUPLICATE KEY UPDATE
                          version = CASE WHEN NOT (
                            title <=> VALUES(title) AND summary <=> VALUES(summary)
                            AND project_type <=> VALUES(project_type) AND visual_style <=> VALUES(visual_style)
                            AND tech_stack <=> VALUES(tech_stack) AND deadline <=> VALUES(deadline)
                            AND budget_intent <=> VALUES(budget_intent) AND school_requirement <=> VALUES(school_requirement)
                            AND contact_hash <=> VALUES(contact_hash) AND contact_encrypted <=> VALUES(contact_encrypted)
                            AND complexity <=> VALUES(complexity) AND quality_score <=> VALUES(quality_score)
                            AND quality_level <=> VALUES(quality_level) AND status <=> VALUES(status)
                            AND owner_admin_id <=> VALUES(owner_admin_id)
                          ) AND (@bishe_version_allowed := VALUES(version) >= version)
                          THEN GREATEST(version + 1, VALUES(version))
                          ELSE version + 0 * (@bishe_version_allowed := VALUES(version) >= version) END,
                          title = IF(@bishe_version_allowed, VALUES(title), title),
                          summary = IF(@bishe_version_allowed, VALUES(summary), summary),
                          project_type = IF(@bishe_version_allowed, VALUES(project_type), project_type),
                          visual_style = IF(@bishe_version_allowed, VALUES(visual_style), visual_style),
                          tech_stack = IF(@bishe_version_allowed, VALUES(tech_stack), tech_stack),
                          deadline = IF(@bishe_version_allowed, VALUES(deadline), deadline),
                          budget_intent = IF(@bishe_version_allowed, VALUES(budget_intent), budget_intent),
                          school_requirement = IF(@bishe_version_allowed, VALUES(school_requirement), school_requirement),
                          contact_hash = IF(@bishe_version_allowed, VALUES(contact_hash), contact_hash),
                          contact_masked = IF(@bishe_version_allowed, VALUES(contact_masked), contact_masked),
                          contact_encrypted = IF(@bishe_version_allowed, VALUES(contact_encrypted), contact_encrypted),
                          complexity = IF(@bishe_version_allowed, VALUES(complexity), complexity),
                          quality_score = IF(@bishe_version_allowed, VALUES(quality_score), quality_score),
                          quality_level = IF(@bishe_version_allowed, VALUES(quality_level), quality_level),
                          status = IF(@bishe_version_allowed, VALUES(status), status),
                          owner_admin_id = IF(@bishe_version_allowed, VALUES(owner_admin_id), owner_admin_id),
                          updated_at = IF(@bishe_version_allowed, VALUES(updated_at), updated_at)
                        """;
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, lead.getId());
                    statement.setString(2, defaultText(lead.getTitle(), "未命名需求"));
                    statement.setString(3, lead.getSummary());
                    statement.setString(4, defaultText(lead.getProjectType(), "未填写"));
                    statement.setString(5, defaultText(lead.getVisualStyle(), "商务系统风"));
                    statement.setString(6, defaultText(lead.getTechStack(), "Spring Boot"));
                    statement.setString(7, lead.getDeadline());
                    statement.setString(8, lead.getBudgetIntent());
                    statement.setString(9, lead.getSchoolRequirement());
                    statement.setString(10, contact.isBlank() ? null : sha256(contact.toLowerCase(Locale.ROOT)));
                    statement.setString(11, PrivacySanitizer.maskContact(contact));
                    statement.setBytes(12, encryptContact(contact));
                    statement.setString(13, lead.getComplexity());
                    statement.setInt(14, lead.getQualityScore());
                    statement.setString(15, lead.getQualityLevel());
                    statement.setString(16, lead.getStatus() == null ? "NEW" : lead.getStatus().name());
                    statement.setString(17, adminIdOrNull(lead.getOwner()));
                    statement.setTimestamp(18, timestamp(defaultTime(lead.getCreatedAt())));
                    statement.setTimestamp(19, timestamp(defaultTime(lead.getUpdatedAt())));
                    statement.setLong(20, Math.max(1L, lead.getVersion()));
                    statement.executeUpdate();
                }
                replaceLeadItems(connection, "lead_modules", "module_name", lead.getId(), safeList(lead.getModules()));
                replaceLeadItems(connection, "lead_deliverables", "deliverable_name", lead.getId(), safeList(lead.getDeliverables()));
                replaceLeadItems(connection, "lead_risk_tags", "tag_name", lead.getId(), safeList(lead.getRiskTags()));
                replaceLeadLogs(connection, lead.getId(), safeList(lead.getCommunicationLogs()));
                replaceInternalWorkOrder(connection, lead);
            }
            return null;
        });
    }

    @Override
    public List<Quote> readQuotes() {
        return withConnection(connection -> {
            List<Quote> quotes = new ArrayList<>();
            String sql = """
                    SELECT id, lead_id, package_type, base_amount, module_amount, style_amount,
                           material_amount, urgent_amount, total_amount, deposit_amount,
                           final_amount, status, created_at, version
                    FROM quotes
                    ORDER BY created_at DESC
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    Quote quote = new Quote();
                    quote.setId(rows.getString("id"));
                    quote.setLeadId(rows.getString("lead_id"));
                    quote.setPackageType(rows.getString("package_type"));
                    quote.setBaseAmount(money(rows.getBigDecimal("base_amount")));
                    quote.setModuleAmount(money(rows.getBigDecimal("module_amount")));
                    quote.setStyleAmount(money(rows.getBigDecimal("style_amount")));
                    quote.setMaterialAmount(money(rows.getBigDecimal("material_amount")));
                    quote.setUrgentAmount(money(rows.getBigDecimal("urgent_amount")));
                    quote.setTotalAmount(money(rows.getBigDecimal("total_amount")));
                    quote.setDepositAmount(money(rows.getBigDecimal("deposit_amount")));
                    quote.setFinalAmount(money(rows.getBigDecimal("final_amount")));
                    quote.setStatus(rows.getString("status"));
                    quote.setCreatedAt(localDateTime(rows.getTimestamp("created_at")));
                    quote.setVersion(rows.getLong("version"));
                    quote.setScopeItems(readQuoteItems(connection, "quote_scope_items", quote.getId()));
                    quote.setPricingNotes(readQuoteItems(connection, "quote_pricing_notes", quote.getId()));
                    quotes.add(quote);
                }
            }
            return quotes;
        });
    }

    @Override
    public void writeQuotes(List<Quote> quotes) {
        withConnection(connection -> {
            for (Quote quote : safeList(quotes)) {
                String sql = """
                        INSERT INTO quotes (
                          id, lead_id, package_type, base_amount, module_amount, style_amount,
                          material_amount, urgent_amount, discount_amount, total_amount,
                          deposit_amount, final_amount, status, created_at, version
                        )
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, 0.00, ?, ?, ?, ?, ?, ?)
                        ON DUPLICATE KEY UPDATE
                          version = CASE WHEN NOT (
                            lead_id <=> VALUES(lead_id) AND package_type <=> VALUES(package_type)
                            AND base_amount <=> VALUES(base_amount) AND module_amount <=> VALUES(module_amount)
                            AND style_amount <=> VALUES(style_amount) AND material_amount <=> VALUES(material_amount)
                            AND urgent_amount <=> VALUES(urgent_amount) AND discount_amount <=> VALUES(discount_amount)
                            AND total_amount <=> VALUES(total_amount) AND deposit_amount <=> VALUES(deposit_amount)
                            AND final_amount <=> VALUES(final_amount) AND status <=> VALUES(status)
                          ) AND (@bishe_version_allowed := VALUES(version) >= version)
                          THEN GREATEST(version + 1, VALUES(version))
                          ELSE version + 0 * (@bishe_version_allowed := VALUES(version) >= version) END,
                          lead_id = IF(@bishe_version_allowed, VALUES(lead_id), lead_id),
                          package_type = IF(@bishe_version_allowed, VALUES(package_type), package_type),
                          base_amount = IF(@bishe_version_allowed, VALUES(base_amount), base_amount),
                          module_amount = IF(@bishe_version_allowed, VALUES(module_amount), module_amount),
                          style_amount = IF(@bishe_version_allowed, VALUES(style_amount), style_amount),
                          material_amount = IF(@bishe_version_allowed, VALUES(material_amount), material_amount),
                          urgent_amount = IF(@bishe_version_allowed, VALUES(urgent_amount), urgent_amount),
                          discount_amount = IF(@bishe_version_allowed, VALUES(discount_amount), discount_amount),
                          total_amount = IF(@bishe_version_allowed, VALUES(total_amount), total_amount),
                          deposit_amount = IF(@bishe_version_allowed, VALUES(deposit_amount), deposit_amount),
                          final_amount = IF(@bishe_version_allowed, VALUES(final_amount), final_amount),
                          status = IF(@bishe_version_allowed, VALUES(status), status),
                          updated_at = IF(@bishe_version_allowed, NOW(), updated_at)
                        """;
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, quote.getId());
                    statement.setString(2, quote.getLeadId());
                    statement.setString(3, defaultText(quote.getPackageType(), "标准答辩版"));
                    statement.setBigDecimal(4, money(quote.getBaseAmount()));
                    statement.setBigDecimal(5, money(quote.getModuleAmount()));
                    statement.setBigDecimal(6, money(quote.getStyleAmount()));
                    statement.setBigDecimal(7, money(quote.getMaterialAmount()));
                    statement.setBigDecimal(8, money(quote.getUrgentAmount()));
                    statement.setBigDecimal(9, money(quote.getTotalAmount()));
                    statement.setBigDecimal(10, money(quote.getDepositAmount()));
                    statement.setBigDecimal(11, money(quote.getFinalAmount()));
                    statement.setString(12, defaultText(quote.getStatus(), "ACTIVE"));
                    statement.setTimestamp(13, timestamp(defaultTime(quote.getCreatedAt())));
                    statement.setLong(14, Math.max(1L, quote.getVersion()));
                    statement.executeUpdate();
                }
                replaceQuoteItems(connection, "quote_scope_items", quote.getId(), safeList(quote.getScopeItems()));
                replaceQuoteItems(connection, "quote_pricing_notes", quote.getId(), safeList(quote.getPricingNotes()));
            }
            return null;
        });
    }

    @Override
    public List<ServiceOrder> readOrders() {
        return withConnection(connection -> {
            List<ServiceOrder> orders = new ArrayList<>();
            String sql = """
                    SELECT id, lead_id, quote_id, title, customer_contact_masked, customer_contact_encrypted,
                           total_amount, paid_amount, unpaid_amount, status, current_stage,
                           progress_percent, delivery_deadline, created_at, updated_at, version
                    FROM service_orders
                    ORDER BY updated_at DESC
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    ServiceOrder order = new ServiceOrder();
                    order.setId(rows.getString("id"));
                    order.setLeadId(rows.getString("lead_id"));
                    order.setQuoteId(rows.getString("quote_id"));
                    order.setTitle(rows.getString("title"));
                    order.setCustomerContact(rawOrMasked(rows.getBytes("customer_contact_encrypted"), rows.getString("customer_contact_masked")));
                    order.setTotalAmount(money(rows.getBigDecimal("total_amount")));
                    order.setPaidAmount(money(rows.getBigDecimal("paid_amount")));
                    order.setUnpaidAmount(money(rows.getBigDecimal("unpaid_amount")));
                    order.setStatus(orderStatus(rows.getString("status")));
                    order.setCurrentStage(rows.getString("current_stage"));
                    order.setProgressPercent(rows.getInt("progress_percent"));
                    order.setDeliveryDeadline(localDateTime(rows.getTimestamp("delivery_deadline")));
                    order.setCreatedAt(localDateTime(rows.getTimestamp("created_at")));
                    order.setUpdatedAt(localDateTime(rows.getTimestamp("updated_at")));
                    order.setVersion(rows.getLong("version"));
                    order.setMilestones(readOrderMilestones(connection, order.getId()));
                    orders.add(order);
                }
            }
            return orders;
        });
    }

    @Override
    public void writeOrders(List<ServiceOrder> orders) {
        withConnection(connection -> {
            for (ServiceOrder order : safeList(orders)) {
                String contact = defaultText(order.getCustomerContact(), "");
                String sql = """
                        INSERT INTO service_orders (
                          id, lead_id, quote_id, title, customer_contact_hash, customer_contact_masked,
                          customer_contact_encrypted, total_amount, paid_amount, unpaid_amount,
                          status, current_stage, progress_percent, delivery_deadline, created_at, updated_at, version
                        )
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        ON DUPLICATE KEY UPDATE
                          version = CASE WHEN NOT (
                            title <=> VALUES(title) AND customer_contact_hash <=> VALUES(customer_contact_hash)
                            AND customer_contact_encrypted <=> VALUES(customer_contact_encrypted)
                            AND total_amount <=> VALUES(total_amount) AND paid_amount <=> VALUES(paid_amount)
                            AND unpaid_amount <=> VALUES(unpaid_amount) AND status <=> VALUES(status)
                            AND current_stage <=> VALUES(current_stage)
                            AND progress_percent <=> VALUES(progress_percent)
                            AND delivery_deadline <=> VALUES(delivery_deadline)
                          ) AND (@bishe_version_allowed := VALUES(version) >= version)
                          THEN GREATEST(version + 1, VALUES(version))
                          ELSE version + 0 * (@bishe_version_allowed := VALUES(version) >= version) END,
                          title = IF(@bishe_version_allowed, VALUES(title), title),
                          customer_contact_hash = IF(@bishe_version_allowed, VALUES(customer_contact_hash), customer_contact_hash),
                          customer_contact_masked = IF(@bishe_version_allowed, VALUES(customer_contact_masked), customer_contact_masked),
                          customer_contact_encrypted = IF(@bishe_version_allowed, VALUES(customer_contact_encrypted), customer_contact_encrypted),
                          total_amount = IF(@bishe_version_allowed, VALUES(total_amount), total_amount),
                          paid_amount = IF(@bishe_version_allowed, VALUES(paid_amount), paid_amount),
                          unpaid_amount = IF(@bishe_version_allowed, VALUES(unpaid_amount), unpaid_amount),
                          status = IF(@bishe_version_allowed, VALUES(status), status),
                          current_stage = IF(@bishe_version_allowed, VALUES(current_stage), current_stage),
                          progress_percent = IF(@bishe_version_allowed, VALUES(progress_percent), progress_percent),
                          delivery_deadline = IF(@bishe_version_allowed, VALUES(delivery_deadline), delivery_deadline),
                          updated_at = IF(@bishe_version_allowed, VALUES(updated_at), updated_at)
                        """;
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, order.getId());
                    statement.setString(2, order.getLeadId());
                    statement.setString(3, order.getQuoteId());
                    statement.setString(4, defaultText(order.getTitle(), "未命名订单"));
                    statement.setString(5, contact.isBlank() ? null : sha256(contact.toLowerCase(Locale.ROOT)));
                    statement.setString(6, PrivacySanitizer.maskContact(contact));
                    statement.setBytes(7, encryptContact(contact));
                    statement.setBigDecimal(8, money(order.getTotalAmount()));
                    statement.setBigDecimal(9, money(order.getPaidAmount()));
                    statement.setBigDecimal(10, money(order.getUnpaidAmount()));
                    statement.setString(11, order.getStatus() == null ? "REQUIREMENT_CONFIRMING" : order.getStatus().name());
                    statement.setString(12, defaultText(order.getCurrentStage(), "需求确认"));
                    statement.setInt(13, order.getProgressPercent());
                    statement.setTimestamp(14, timestamp(order.getDeliveryDeadline()));
                    statement.setTimestamp(15, timestamp(defaultTime(order.getCreatedAt())));
                    statement.setTimestamp(16, timestamp(defaultTime(order.getUpdatedAt())));
                    statement.setLong(17, Math.max(1L, order.getVersion()));
                    statement.executeUpdate();
                }
                replaceOrderMilestones(connection, order.getId(), safeList(order.getMilestones()));
            }
            return null;
        });
    }

    @Override
    public List<Payment> readPayments() {
        return withConnection(connection -> {
            List<Payment> payments = new ArrayList<>();
            String sql = """
                    SELECT id, order_id, payment_type, channel, client_request_id, amount,
                           status, transaction_no, callback_payload, created_at, paid_at, version
                    FROM payments
                    ORDER BY created_at DESC
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    Payment payment = new Payment();
                    payment.setId(rows.getString("id"));
                    payment.setOrderId(rows.getString("order_id"));
                    payment.setPaymentType(rows.getString("payment_type"));
                    payment.setChannel(rows.getString("channel"));
                    payment.setClientRequestId(rows.getString("client_request_id"));
                    payment.setAmount(money(rows.getBigDecimal("amount")));
                    payment.setStatus(paymentStatus(rows.getString("status")));
                    payment.setTransactionNo(rows.getString("transaction_no"));
                    payment.setCallbackPayload(rows.getString("callback_payload"));
                    payment.setCreatedAt(localDateTime(rows.getTimestamp("created_at")));
                    payment.setPaidAt(localDateTime(rows.getTimestamp("paid_at")));
                    payment.setVersion(rows.getLong("version"));
                    payments.add(payment);
                }
            }
            return payments;
        });
    }

    @Override
    public void writePayments(List<Payment> payments) {
        withConnection(connection -> {
            for (Payment payment : safeList(payments)) {
                // 如果有client_request_id，先检查是否已存在（防止并发覆盖）
                String clientRequestId = blankToNull(payment.getClientRequestId());
                if (clientRequestId != null) {
                    String checkSql = "SELECT id FROM payments WHERE client_request_id = ?";
                    try (PreparedStatement checkStmt = connection.prepareStatement(checkSql)) {
                        checkStmt.setString(1, clientRequestId);
                        try (ResultSet rs = checkStmt.executeQuery()) {
                            if (rs.next()) {
                                String existingId = rs.getString("id");
                                if (!existingId.equals(payment.getId())) {
                                    throw new IllegalStateException("支付幂等键已被其他支付单使用: " + clientRequestId);
                                }
                                // 如果是同一个ID，继续执行UPDATE
                            }
                        }
                    }
                }

                String sql = """
                        INSERT INTO payments (
                          id, order_id, payment_type, channel, client_request_id, amount,
                          status, transaction_no, callback_payload, created_at, paid_at, version
                        )
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        ON DUPLICATE KEY UPDATE
                          version = CASE WHEN NOT (
                            order_id <=> VALUES(order_id) AND payment_type <=> VALUES(payment_type)
                            AND channel <=> VALUES(channel) AND amount <=> VALUES(amount)
                            AND status <=> VALUES(status) AND transaction_no <=> VALUES(transaction_no)
                            AND callback_payload <=> VALUES(callback_payload) AND paid_at <=> VALUES(paid_at)
                          ) AND (@bishe_version_allowed := VALUES(version) >= version)
                          THEN GREATEST(version + 1, VALUES(version))
                          ELSE version + 0 * (@bishe_version_allowed := VALUES(version) >= version) END,
                          order_id = IF(@bishe_version_allowed, VALUES(order_id), order_id),
                          payment_type = IF(@bishe_version_allowed, VALUES(payment_type), payment_type),
                          channel = IF(@bishe_version_allowed, VALUES(channel), channel),
                          amount = IF(@bishe_version_allowed, VALUES(amount), amount),
                          status = IF(@bishe_version_allowed, VALUES(status), status),
                          transaction_no = IF(@bishe_version_allowed, VALUES(transaction_no), transaction_no),
                          callback_payload = IF(@bishe_version_allowed, VALUES(callback_payload), callback_payload),
                          paid_at = IF(@bishe_version_allowed, VALUES(paid_at), paid_at)
                        """;
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, payment.getId());
                    statement.setString(2, payment.getOrderId());
                    statement.setString(3, defaultText(payment.getPaymentType(), "deposit"));
                    statement.setString(4, defaultText(payment.getChannel(), "WECHAT"));
                    statement.setString(5, clientRequestId);
                    statement.setBigDecimal(6, money(payment.getAmount()));
                    statement.setString(7, payment.getStatus() == null ? "PENDING" : payment.getStatus().name());
                    statement.setString(8, blankToNull(payment.getTransactionNo()));
                    statement.setString(9, payment.getCallbackPayload());
                    statement.setTimestamp(10, timestamp(defaultTime(payment.getCreatedAt())));
                    statement.setTimestamp(11, timestamp(payment.getPaidAt()));
                    statement.setLong(12, Math.max(1L, payment.getVersion()));
                    statement.executeUpdate();
                }
            }
            return null;
        });
    }

    @Override
    public List<Refund> readRefunds() {
        return withConnection(connection -> {
            List<Refund> refunds = new ArrayList<>();
            String sql = """
                    SELECT id, payment_id, order_id, request_amount, approved_amount, reason,
                           status, reviewed_by_name, reviewed_at, created_at, version
                    FROM refunds
                    ORDER BY created_at DESC
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    Refund refund = new Refund();
                    refund.setId(rows.getString("id"));
                    refund.setPaymentId(rows.getString("payment_id"));
                    refund.setOrderId(rows.getString("order_id"));
                    refund.setRequestAmount(money(rows.getBigDecimal("request_amount")));
                    refund.setApprovedAmount(money(rows.getBigDecimal("approved_amount")));
                    refund.setReason(rows.getString("reason"));
                    refund.setStatus(rows.getString("status"));
                    refund.setReviewedBy(rows.getString("reviewed_by_name"));
                    refund.setReviewedAt(localDateTime(rows.getTimestamp("reviewed_at")));
                    refund.setCreatedAt(localDateTime(rows.getTimestamp("created_at")));
                    refund.setVersion(rows.getLong("version"));
                    refunds.add(refund);
                }
            }
            return refunds;
        });
    }

    @Override
    public void writeRefunds(List<Refund> refunds) {
        withConnection(connection -> {
            for (Refund refund : safeList(refunds)) {
                String sql = """
                        INSERT INTO refunds (
                          id, payment_id, order_id, request_amount, approved_amount, reason,
                          status, reviewed_by_admin_id, reviewed_by_name, reviewed_at, created_at, version
                        )
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        ON DUPLICATE KEY UPDATE
                          version = CASE WHEN NOT (
                            payment_id <=> VALUES(payment_id) AND order_id <=> VALUES(order_id)
                            AND request_amount <=> VALUES(request_amount)
                            AND approved_amount <=> VALUES(approved_amount) AND reason <=> VALUES(reason)
                            AND status <=> VALUES(status)
                            AND reviewed_by_admin_id <=> VALUES(reviewed_by_admin_id)
                            AND reviewed_by_name <=> VALUES(reviewed_by_name)
                            AND reviewed_at <=> VALUES(reviewed_at)
                          ) AND (@bishe_version_allowed := VALUES(version) >= version)
                          THEN GREATEST(version + 1, VALUES(version))
                          ELSE version + 0 * (@bishe_version_allowed := VALUES(version) >= version) END,
                          payment_id = IF(@bishe_version_allowed, VALUES(payment_id), payment_id),
                          order_id = IF(@bishe_version_allowed, VALUES(order_id), order_id),
                          request_amount = IF(@bishe_version_allowed, VALUES(request_amount), request_amount),
                          approved_amount = IF(@bishe_version_allowed, VALUES(approved_amount), approved_amount),
                          reason = IF(@bishe_version_allowed, VALUES(reason), reason),
                          status = IF(@bishe_version_allowed, VALUES(status), status),
                          reviewed_by_admin_id = IF(@bishe_version_allowed, VALUES(reviewed_by_admin_id), reviewed_by_admin_id),
                          reviewed_by_name = IF(@bishe_version_allowed, VALUES(reviewed_by_name), reviewed_by_name),
                          reviewed_at = IF(@bishe_version_allowed, VALUES(reviewed_at), reviewed_at)
                        """;
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, refund.getId());
                    statement.setString(2, refund.getPaymentId());
                    statement.setString(3, refund.getOrderId());
                    statement.setBigDecimal(4, money(refund.getRequestAmount()));
                    statement.setBigDecimal(5, money(refund.getApprovedAmount()));
                    statement.setString(6, defaultText(refund.getReason(), "用户申请退款"));
                    statement.setString(7, defaultText(refund.getStatus(), "PENDING_REVIEW"));
                    statement.setString(8, adminIdOrNull(refund.getReviewedBy()));
                    statement.setString(9, refund.getReviewedBy());
                    statement.setTimestamp(10, timestamp(refund.getReviewedAt()));
                    statement.setTimestamp(11, timestamp(defaultTime(refund.getCreatedAt())));
                    statement.setLong(12, Math.max(1L, refund.getVersion()));
                    statement.executeUpdate();
                }
            }
            return null;
        });
    }
    @Override
    public List<DeliverableFile> readDeliverables() {
        return withConnection(connection -> {
            List<DeliverableFile> deliverables = new ArrayList<>();
            String sql = """
                    SELECT f.id, f.order_id, f.file_name, f.file_type, f.file_url, f.file_size,
                           f.stage, f.uploaded_by_name, f.created_at, f.version
                    FROM deliverable_files f
                    ORDER BY f.created_at DESC
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    DeliverableFile file = new DeliverableFile();
                    file.setId(rows.getString("id"));
                    file.setOrderId(rows.getString("order_id"));
                    file.setFileName(rows.getString("file_name"));
                    file.setFileType(rows.getString("file_type"));
                    file.setFileUrl(rows.getString("file_url"));
                    file.setFileSize(rows.getLong("file_size"));
                    file.setStage(rows.getString("stage"));
                    file.setUploadedBy(defaultText(rows.getString("uploaded_by_name"), "运营"));
                    file.setCreatedAt(localDateTime(rows.getTimestamp("created_at")));
                    file.setVersion(rows.getLong("version"));
                    deliverables.add(file);
                }
            }
            return deliverables;
        });
    }

    @Override
    public void writeDeliverables(List<DeliverableFile> deliverables) {
        withConnection(connection -> {
            for (DeliverableFile file : safeList(deliverables)) {
                String id = defaultText(file.getId(), IdGenerator.next("FILE"));
                String fileUrl = defaultText(file.getFileUrl(), "/files/" + id);
                String sql = """
                        INSERT INTO deliverable_files (
                          id, order_id, file_name, file_type, storage_key, file_url, file_size,
                          stage, uploaded_by_admin_id, uploaded_by_student_id, created_at, version
                        )
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        ON DUPLICATE KEY UPDATE
                          version = CASE WHEN NOT (
                            order_id <=> VALUES(order_id) AND file_name <=> VALUES(file_name)
                            AND file_type <=> VALUES(file_type) AND storage_key <=> VALUES(storage_key)
                            AND file_url <=> VALUES(file_url) AND file_size <=> VALUES(file_size)
                            AND stage <=> VALUES(stage)
                            AND uploaded_by_admin_id <=> VALUES(uploaded_by_admin_id)
                            AND uploaded_by_student_id <=> VALUES(uploaded_by_student_id)
                          ) AND (@bishe_version_allowed := VALUES(version) >= version)
                          THEN GREATEST(version + 1, VALUES(version))
                          ELSE version + 0 * (@bishe_version_allowed := VALUES(version) >= version) END,
                          order_id = IF(@bishe_version_allowed, VALUES(order_id), order_id),
                          file_name = IF(@bishe_version_allowed, VALUES(file_name), file_name),
                          file_type = IF(@bishe_version_allowed, VALUES(file_type), file_type),
                          storage_key = IF(@bishe_version_allowed, VALUES(storage_key), storage_key),
                          file_url = IF(@bishe_version_allowed, VALUES(file_url), file_url),
                          file_size = IF(@bishe_version_allowed, VALUES(file_size), file_size),
                          stage = IF(@bishe_version_allowed, VALUES(stage), stage),
                          uploaded_by_admin_id = IF(@bishe_version_allowed, VALUES(uploaded_by_admin_id), uploaded_by_admin_id),
                          uploaded_by_student_id = IF(@bishe_version_allowed, VALUES(uploaded_by_student_id), uploaded_by_student_id)
                        """;
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, id);
                    statement.setString(2, file.getOrderId());
                    statement.setString(3, defaultText(file.getFileName(), "项目资料.zip"));
                    statement.setString(4, defaultText(file.getFileType(), "archive"));
                    statement.setString(5, "deliverables/" + id);
                    statement.setString(6, fileUrl);
                    statement.setLong(7, Math.max(0L, file.getFileSize()));
                    statement.setString(8, defaultText(file.getStage(), "完整交付"));
                    statement.setString(9, adminIdOrNull(file.getUploadedBy()));
                    statement.setString(10, studentIdOrNull(file.getUploadedBy()));
                    statement.setTimestamp(11, timestamp(defaultTime(file.getCreatedAt())));
                    statement.setLong(12, Math.max(1L, file.getVersion()));
                    statement.executeUpdate();
                }
            }
            return null;
        });
    }
    @Override
    public List<ProjectTemplate> readTemplates() {
        return withConnection(connection -> {
            List<ProjectTemplate> templates = new ArrayList<>();
            String sql = """
                    SELECT id, template_name, project_type, tech_stack, database_template,
                           page_template, delivery_template, status, created_at
                    FROM project_templates
                    ORDER BY created_at DESC
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    ProjectTemplate template = new ProjectTemplate();
                    template.setId(rows.getString("id"));
                    template.setTemplateName(rows.getString("template_name"));
                    template.setProjectType(rows.getString("project_type"));
                    template.setTechStack(rows.getString("tech_stack"));
                    template.setDatabaseTemplate(rows.getString("database_template"));
                    template.setPageTemplate(rows.getString("page_template"));
                    template.setDeliveryTemplate(rows.getString("delivery_template"));
                    template.setStatus(rows.getString("status"));
                    template.setCreatedAt(localDateTime(rows.getTimestamp("created_at")));
                    template.setDefaultModules(readChildItems(connection, "project_template_modules", "template_id", "module_name", template.getId()));
                    templates.add(template);
                }
            }
            return templates;
        });
    }

    @Override
    public void writeTemplates(List<ProjectTemplate> templates) {
        withConnection(connection -> {
            for (ProjectTemplate template : safeList(templates)) {
                String sql = """
                        INSERT INTO project_templates (
                          id, template_name, project_type, tech_stack, database_template,
                          page_template, delivery_template, status, created_at
                        )
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                        ON DUPLICATE KEY UPDATE
                          template_name = VALUES(template_name),
                          project_type = VALUES(project_type),
                          tech_stack = VALUES(tech_stack),
                          database_template = VALUES(database_template),
                          page_template = VALUES(page_template),
                          delivery_template = VALUES(delivery_template),
                          status = VALUES(status)
                        """;
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, template.getId());
                    statement.setString(2, defaultText(template.getTemplateName(), "项目模板"));
                    statement.setString(3, defaultText(template.getProjectType(), "毕业设计系统"));
                    statement.setString(4, defaultText(template.getTechStack(), "Spring Boot + MySQL"));
                    statement.setString(5, template.getDatabaseTemplate());
                    statement.setString(6, template.getPageTemplate());
                    statement.setString(7, template.getDeliveryTemplate());
                    statement.setString(8, defaultText(template.getStatus(), "ACTIVE"));
                    statement.setTimestamp(9, timestamp(defaultTime(template.getCreatedAt())));
                    statement.executeUpdate();
                }
                replaceChildItems(connection, "project_template_modules", "template_id", "module_name", template.getId(), safeList(template.getDefaultModules()));
            }
            return null;
        });
    }
    @Override
    public List<OperationLog> readLogs() {
        return withConnection(connection -> {
            List<OperationLog> logs = new ArrayList<>();
            String sql = """
                    SELECT id, actor_name, action, target_type, target_id, content, created_at
                    FROM operation_logs
                    ORDER BY created_at DESC
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    OperationLog log = new OperationLog();
                    log.setId(rows.getString("id"));
                    log.setActor(rows.getString("actor_name"));
                    log.setAction(rows.getString("action"));
                    log.setTargetType(rows.getString("target_type"));
                    log.setTargetId(rows.getString("target_id"));
                    log.setContent(rows.getString("content"));
                    log.setCreatedAt(localDateTime(rows.getTimestamp("created_at")));
                    logs.add(log);
                }
            }
            return logs;
        });
    }

    @Override
    public void writeLogs(List<OperationLog> logs) {
        withConnection(connection -> {
            for (OperationLog log : safeList(logs)) {
                String sql = """
                        INSERT INTO operation_logs (
                          id, actor_admin_id, actor_name, action, target_type, target_id, content, created_at
                        )
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                        ON DUPLICATE KEY UPDATE
                          actor_admin_id = VALUES(actor_admin_id),
                          actor_name = VALUES(actor_name),
                          action = VALUES(action),
                          target_type = VALUES(target_type),
                          target_id = VALUES(target_id),
                          content = VALUES(content)
                        """;
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, log.getId());
                    statement.setString(2, adminIdOrNull(log.getActor()));
                    statement.setString(3, defaultText(log.getActor(), "system"));
                    statement.setString(4, defaultText(log.getAction(), "operate"));
                    statement.setString(5, defaultText(log.getTargetType(), "unknown"));
                    statement.setString(6, log.getTargetId());
                    statement.setString(7, log.getContent());
                    statement.setTimestamp(8, timestamp(defaultTime(log.getCreatedAt())));
                    statement.executeUpdate();
                }
            }
            return null;
        });
    }

    @Override
    public List<NotificationItem> readNotifications() {
        return withConnection(connection -> {
            List<NotificationItem> notifications = new ArrayList<>();
            String sql = """
                    SELECT id, audience, scene, title, content, level, is_read, created_at
                    FROM notification_items
                    ORDER BY created_at DESC
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    NotificationItem item = new NotificationItem();
                    item.setId(rows.getString("id"));
                    item.setAudience(rows.getString("audience"));
                    item.setScene(rows.getString("scene"));
                    item.setTitle(rows.getString("title"));
                    item.setContent(rows.getString("content"));
                    item.setLevel(rows.getString("level"));
                    item.setRead(rows.getBoolean("is_read"));
                    item.setCreatedAt(localDateTime(rows.getTimestamp("created_at")));
                    notifications.add(item);
                }
            }
            return notifications;
        });
    }

    @Override
    public void writeNotifications(List<NotificationItem> notifications) {
        withConnection(connection -> {
            for (NotificationItem item : safeList(notifications)) {
                String sql = """
                        INSERT INTO notification_items (
                          id, audience, scene, title, content, level, is_read, created_at, read_at
                        )
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                        ON DUPLICATE KEY UPDATE
                          audience = VALUES(audience),
                          scene = VALUES(scene),
                          title = VALUES(title),
                          content = VALUES(content),
                          level = VALUES(level),
                          is_read = VALUES(is_read),
                          read_at = CASE
                            WHEN VALUES(is_read) = 1 AND read_at IS NULL THEN VALUES(read_at)
                            WHEN VALUES(is_read) = 0 THEN NULL
                            ELSE read_at
                          END
                        """;
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, item.getId());
                    statement.setString(2, defaultText(item.getAudience(), "admin"));
                    statement.setString(3, defaultText(item.getScene(), "general"));
                    statement.setString(4, defaultText(item.getTitle(), "系统通知"));
                    statement.setString(5, item.getContent());
                    statement.setString(6, defaultText(item.getLevel(), "INFO"));
                    statement.setBoolean(7, item.isRead());
                    statement.setTimestamp(8, timestamp(defaultTime(item.getCreatedAt())));
                    statement.setTimestamp(9, item.isRead() ? timestamp(LocalDateTime.now()) : null);
                    statement.executeUpdate();
                }
            }
            return null;
        });
    }
    @Override
    public List<AfterSalesTicket> readTickets() {
        return withConnection(connection -> {
            List<AfterSalesTicket> tickets = new ArrayList<>();
            String sql = """
                    SELECT id, order_id, category, title, content, status, priority,
                           handler_name, resolution, created_at, updated_at, resolved_at, version
                    FROM after_sales_tickets
                    ORDER BY updated_at DESC
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    AfterSalesTicket ticket = new AfterSalesTicket();
                    ticket.setId(rows.getString("id"));
                    ticket.setOrderId(rows.getString("order_id"));
                    ticket.setCategory(rows.getString("category"));
                    ticket.setTitle(rows.getString("title"));
                    ticket.setContent(rows.getString("content"));
                    ticket.setStatus(rows.getString("status"));
                    ticket.setPriority(rows.getString("priority"));
                    ticket.setHandler(defaultText(rows.getString("handler_name"), "未分配"));
                    ticket.setResolution(rows.getString("resolution"));
                    ticket.setCreatedAt(localDateTime(rows.getTimestamp("created_at")));
                    ticket.setUpdatedAt(localDateTime(rows.getTimestamp("updated_at")));
                    ticket.setResolvedAt(localDateTime(rows.getTimestamp("resolved_at")));
                    ticket.setVersion(rows.getLong("version"));
                    tickets.add(ticket);
                }
            }
            return tickets;
        });
    }

    @Override
    public void writeTickets(List<AfterSalesTicket> tickets) {
        withConnection(connection -> {
            for (AfterSalesTicket ticket : safeList(tickets)) {
                String sql = """
                        INSERT INTO after_sales_tickets (
                          id, order_id, category, title, content, status, priority,
                          handler_admin_id, resolution, created_at, updated_at, resolved_at, version
                        )
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        ON DUPLICATE KEY UPDATE
                          version = CASE WHEN NOT (
                            order_id <=> VALUES(order_id) AND category <=> VALUES(category)
                            AND title <=> VALUES(title) AND content <=> VALUES(content)
                            AND status <=> VALUES(status) AND priority <=> VALUES(priority)
                            AND handler_admin_id <=> VALUES(handler_admin_id)
                            AND resolution <=> VALUES(resolution)
                            AND resolved_at <=> VALUES(resolved_at)
                          ) AND (@bishe_version_allowed := VALUES(version) >= version)
                          THEN GREATEST(version + 1, VALUES(version))
                          ELSE version + 0 * (@bishe_version_allowed := VALUES(version) >= version) END,
                          order_id = IF(@bishe_version_allowed, VALUES(order_id), order_id),
                          category = IF(@bishe_version_allowed, VALUES(category), category),
                          title = IF(@bishe_version_allowed, VALUES(title), title),
                          content = IF(@bishe_version_allowed, VALUES(content), content),
                          status = IF(@bishe_version_allowed, VALUES(status), status),
                          priority = IF(@bishe_version_allowed, VALUES(priority), priority),
                          handler_admin_id = IF(@bishe_version_allowed, VALUES(handler_admin_id), handler_admin_id),
                          resolution = IF(@bishe_version_allowed, VALUES(resolution), resolution),
                          updated_at = IF(@bishe_version_allowed, VALUES(updated_at), updated_at),
                          resolved_at = IF(@bishe_version_allowed, VALUES(resolved_at), resolved_at)
                        """;
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, ticket.getId());
                    statement.setString(2, ticket.getOrderId());
                    statement.setString(3, defaultText(ticket.getCategory(), "运行问题"));
                    statement.setString(4, defaultText(ticket.getTitle(), "售后支持请求"));
                    statement.setString(5, defaultText(ticket.getContent(), ""));
                    statement.setString(6, defaultText(ticket.getStatus(), "OPEN"));
                    statement.setString(7, defaultText(ticket.getPriority(), "NORMAL"));
                    statement.setString(8, adminIdOrNull(ticket.getHandler()));
                    statement.setString(9, ticket.getResolution());
                    statement.setTimestamp(10, timestamp(defaultTime(ticket.getCreatedAt())));
                    statement.setTimestamp(11, timestamp(defaultTime(ticket.getUpdatedAt())));
                    statement.setTimestamp(12, timestamp(ticket.getResolvedAt()));
                    statement.setLong(13, Math.max(1L, ticket.getVersion()));
                    statement.executeUpdate();
                }
            }
            return null;
        });
    }
    @Override
    public List<ContentBlock> readContentBlocks() {
        return withConnection(connection -> {
            List<ContentBlock> blocks = new ArrayList<>();
            String sql = """
                    SELECT id, slot, title, subtitle, body, cta_label, cta_target,
                           visual_tag, sort_order, status, updated_at
                    FROM content_blocks
                    ORDER BY sort_order, updated_at DESC
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    ContentBlock block = new ContentBlock();
                    block.setId(rows.getString("id"));
                    block.setSlot(rows.getString("slot"));
                    block.setTitle(rows.getString("title"));
                    block.setSubtitle(rows.getString("subtitle"));
                    block.setBody(rows.getString("body"));
                    block.setCtaLabel(rows.getString("cta_label"));
                    block.setCtaTarget(rows.getString("cta_target"));
                    block.setVisualTag(rows.getString("visual_tag"));
                    block.setSortOrder(rows.getInt("sort_order"));
                    block.setStatus(rows.getString("status"));
                    block.setUpdatedAt(localDateTime(rows.getTimestamp("updated_at")));
                    blocks.add(block);
                }
            }
            return blocks;
        });
    }

    @Override
    public void writeContentBlocks(List<ContentBlock> blocks) {
        withConnection(connection -> {
            for (ContentBlock block : safeList(blocks)) {
                String sql = """
                        INSERT INTO content_blocks (
                          id, slot, title, subtitle, body, cta_label, cta_target,
                          visual_tag, sort_order, status, updated_at
                        )
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        ON DUPLICATE KEY UPDATE
                          slot = VALUES(slot),
                          title = VALUES(title),
                          subtitle = VALUES(subtitle),
                          body = VALUES(body),
                          cta_label = VALUES(cta_label),
                          cta_target = VALUES(cta_target),
                          visual_tag = VALUES(visual_tag),
                          sort_order = VALUES(sort_order),
                          status = VALUES(status),
                          updated_at = VALUES(updated_at)
                        """;
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, block.getId());
                    statement.setString(2, defaultText(block.getSlot(), "homepage"));
                    statement.setString(3, defaultText(block.getTitle(), "运营内容"));
                    statement.setString(4, block.getSubtitle());
                    statement.setString(5, block.getBody());
                    statement.setString(6, block.getCtaLabel());
                    statement.setString(7, block.getCtaTarget());
                    statement.setString(8, block.getVisualTag());
                    statement.setInt(9, block.getSortOrder());
                    statement.setString(10, defaultText(block.getStatus(), "PUBLISHED"));
                    statement.setTimestamp(11, timestamp(defaultTime(block.getUpdatedAt())));
                    statement.executeUpdate();
                }
            }
            return null;
        });
    }
    @Override
    public List<QuoteRule> readQuoteRules() {
        return withConnection(connection -> {
            List<QuoteRule> rules = new ArrayList<>();
            String sql = """
                    SELECT id, rule_type, match_keyword, label, amount, description,
                           sort_order, enabled, updated_at
                    FROM quote_rules
                    ORDER BY sort_order, updated_at DESC
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    QuoteRule rule = new QuoteRule();
                    rule.setId(rows.getString("id"));
                    rule.setRuleType(rows.getString("rule_type"));
                    rule.setMatchKeyword(rows.getString("match_keyword"));
                    rule.setLabel(rows.getString("label"));
                    rule.setAmount(money(rows.getBigDecimal("amount")));
                    rule.setDescription(rows.getString("description"));
                    rule.setSortOrder(rows.getInt("sort_order"));
                    rule.setEnabled(rows.getBoolean("enabled"));
                    rule.setUpdatedAt(localDateTime(rows.getTimestamp("updated_at")));
                    rules.add(rule);
                }
            }
            return rules;
        });
    }

    @Override
    public void writeQuoteRules(List<QuoteRule> rules) {
        withConnection(connection -> {
            for (QuoteRule rule : safeList(rules)) {
                String sql = """
                        INSERT INTO quote_rules (
                          id, rule_type, match_keyword, label, amount, description,
                          sort_order, enabled, updated_at
                        )
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                        ON DUPLICATE KEY UPDATE
                          rule_type = VALUES(rule_type),
                          match_keyword = VALUES(match_keyword),
                          label = VALUES(label),
                          amount = VALUES(amount),
                          description = VALUES(description),
                          sort_order = VALUES(sort_order),
                          enabled = VALUES(enabled),
                          updated_at = VALUES(updated_at)
                        """;
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, rule.getId());
                    statement.setString(2, defaultText(rule.getRuleType(), "STYLE"));
                    statement.setString(3, defaultText(rule.getMatchKeyword(), ""));
                    statement.setString(4, defaultText(rule.getLabel(), "报价规则"));
                    statement.setBigDecimal(5, money(rule.getAmount()));
                    statement.setString(6, rule.getDescription());
                    statement.setInt(7, rule.getSortOrder());
                    statement.setBoolean(8, rule.isEnabled());
                    statement.setTimestamp(9, timestamp(defaultTime(rule.getUpdatedAt())));
                    statement.executeUpdate();
                }
            }
            return null;
        });
    }

    @Override
    public List<StylePreset> readStylePresets() {
        return withConnection(connection -> {
            List<StylePreset> presets = new ArrayList<>();
            String sql = """
                    SELECT id, name, tone, commercial_hook, hero_direction, form_direction,
                           table_direction, chart_direction, motion_direction, status, updated_at
                    FROM style_presets
                    ORDER BY name
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    StylePreset preset = new StylePreset();
                    preset.setId(rows.getString("id"));
                    preset.setName(rows.getString("name"));
                    preset.setTone(rows.getString("tone"));
                    preset.setCommercialHook(rows.getString("commercial_hook"));
                    preset.setHeroDirection(rows.getString("hero_direction"));
                    preset.setFormDirection(rows.getString("form_direction"));
                    preset.setTableDirection(rows.getString("table_direction"));
                    preset.setChartDirection(rows.getString("chart_direction"));
                    preset.setMotionDirection(rows.getString("motion_direction"));
                    preset.setStatus(rows.getString("status"));
                    preset.setUpdatedAt(localDateTime(rows.getTimestamp("updated_at")));
                    preset.setPalette(readChildItems(connection, "style_preset_palette", "style_preset_id", "color_value", preset.getId()));
                    presets.add(preset);
                }
            }
            return presets;
        });
    }

    @Override
    public void writeStylePresets(List<StylePreset> presets) {
        withConnection(connection -> {
            for (StylePreset preset : safeList(presets)) {
                String sql = """
                        INSERT INTO style_presets (
                          id, name, tone, commercial_hook, hero_direction, form_direction,
                          table_direction, chart_direction, motion_direction, status, updated_at
                        )
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        ON DUPLICATE KEY UPDATE
                          name = VALUES(name),
                          tone = VALUES(tone),
                          commercial_hook = VALUES(commercial_hook),
                          hero_direction = VALUES(hero_direction),
                          form_direction = VALUES(form_direction),
                          table_direction = VALUES(table_direction),
                          chart_direction = VALUES(chart_direction),
                          motion_direction = VALUES(motion_direction),
                          status = VALUES(status),
                          updated_at = VALUES(updated_at)
                        """;
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, preset.getId());
                    statement.setString(2, defaultText(preset.getName(), "商业视觉风格"));
                    statement.setString(3, defaultText(preset.getTone(), "Premium"));
                    statement.setString(4, preset.getCommercialHook());
                    statement.setString(5, preset.getHeroDirection());
                    statement.setString(6, preset.getFormDirection());
                    statement.setString(7, preset.getTableDirection());
                    statement.setString(8, preset.getChartDirection());
                    statement.setString(9, preset.getMotionDirection());
                    statement.setString(10, defaultText(preset.getStatus(), "ACTIVE"));
                    statement.setTimestamp(11, timestamp(defaultTime(preset.getUpdatedAt())));
                    statement.executeUpdate();
                }
                replaceChildItems(connection, "style_preset_palette", "style_preset_id", "color_value", preset.getId(), safeList(preset.getPalette()));
            }
            return null;
        });
    }
    @Override
    public List<StudentAccount> readStudentAccounts() {
        return withConnection(connection -> {
            List<StudentAccount> accounts = new ArrayList<>();
            String sql = """
                    SELECT id, contact_masked, contact_encrypted, display_name, token_hash,
                           status, last_login_at, created_at, version
                    FROM student_accounts
                    ORDER BY created_at DESC
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    accounts.add(mapStudentAccount(rows));
                }
            }
            return accounts;
        });
    }

    @Override
    public StudentAccount readStudentAccountByTokenHash(String tokenHash) {
        if (tokenHash == null || tokenHash.isBlank()) {
            return null;
        }
        return withConnection(connection -> {
            String sql = """
                    SELECT id, contact_masked, contact_encrypted, display_name, token_hash,
                           status, last_login_at, created_at, version
                    FROM student_accounts
                    WHERE token_hash = ?
                    LIMIT 1
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, tokenHash);
                try (ResultSet rows = statement.executeQuery()) {
                    if (rows.next()) {
                        return mapStudentAccount(rows);
                    }
                }
            }
            return null;
        });
    }

    private StudentAccount mapStudentAccount(ResultSet rows) throws SQLException {
        StudentAccount account = new StudentAccount();
        account.setId(rows.getString("id"));
        account.setContact(rawOrMasked(rows.getBytes("contact_encrypted"), rows.getString("contact_masked")));
        account.setDisplayName(rows.getString("display_name"));
        account.setTokenHash(rows.getString("token_hash"));
        account.setStatus(rows.getString("status"));
        account.setLastLoginAt(localDateTime(rows.getTimestamp("last_login_at")));
        account.setCreatedAt(localDateTime(rows.getTimestamp("created_at")));
        account.setVersion(rows.getLong("version"));
        return account;
    }

    @Override
    public void writeStudentAccounts(List<StudentAccount> accounts) {
        withConnection(connection -> {
            for (StudentAccount account : safeList(accounts)) {
                String contact = defaultText(account.getContact(), "");
                String tokenHash = defaultText(account.getTokenHash(), "");
                if (tokenHash.isBlank() && account.getToken() != null && !account.getToken().isBlank()) {
                    tokenHash = sha256(account.getToken().trim());
                    account.setTokenHash(tokenHash);
                }
                if (contact.isBlank()) {
                    throw new IllegalArgumentException("学生账户联系方式不能为空");
                }
                if (tokenHash.isBlank()) {
                    throw new IllegalArgumentException("学生账户令牌不能为空");
                }
                String sql = """
                        INSERT INTO student_accounts (
                          id, contact_hash, contact_masked, contact_encrypted, display_name,
                          token_hash, status, last_login_at, created_at, version
                        )
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        ON DUPLICATE KEY UPDATE
                          version = CASE WHEN NOT (
                            contact_hash <=> VALUES(contact_hash)
                            AND contact_encrypted <=> VALUES(contact_encrypted)
                            AND display_name <=> VALUES(display_name)
                            AND token_hash <=> VALUES(token_hash)
                            AND status <=> VALUES(status)
                            AND last_login_at <=> VALUES(last_login_at)
                          ) AND (@bishe_version_allowed := VALUES(version) >= version)
                          THEN GREATEST(version + 1, VALUES(version))
                          ELSE version + 0 * (@bishe_version_allowed := VALUES(version) >= version) END,
                          contact_hash = IF(@bishe_version_allowed, VALUES(contact_hash), contact_hash),
                          contact_masked = IF(@bishe_version_allowed, VALUES(contact_masked), contact_masked),
                          contact_encrypted = IF(@bishe_version_allowed, VALUES(contact_encrypted), contact_encrypted),
                          display_name = IF(@bishe_version_allowed, VALUES(display_name), display_name),
                          token_hash = IF(@bishe_version_allowed, VALUES(token_hash), token_hash),
                          status = IF(@bishe_version_allowed, VALUES(status), status),
                          last_login_at = IF(@bishe_version_allowed, VALUES(last_login_at), last_login_at)
                        """;
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, account.getId());
                    statement.setString(2, sha256(contact.toLowerCase(Locale.ROOT)));
                    statement.setString(3, PrivacySanitizer.maskContact(contact));
                    statement.setBytes(4, encryptContact(contact));
                    statement.setString(5, account.getDisplayName());
                    statement.setString(6, tokenHash);
                    statement.setString(7, defaultText(account.getStatus(), "ACTIVE"));
                    statement.setTimestamp(8, timestamp(account.getLastLoginAt()));
                    statement.setTimestamp(9, timestamp(defaultTime(account.getCreatedAt())));
                    statement.setLong(10, Math.max(1L, account.getVersion()));
                    statement.executeUpdate();
                }
            }
            return null;
        });
    }
    @Override
    public List<ServicePackage> readServicePackages() {
        return withConnection(connection -> {
            List<ServicePackage> packages = new ArrayList<>();
            String sql = """
                    SELECT id, name, badge, target_user, description, anchor_price, deposit_rate,
                           visual_level, delivery_cycle, sort_order, status, updated_at
                    FROM service_packages
                    ORDER BY sort_order, updated_at DESC
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    ServicePackage item = new ServicePackage();
                    item.setId(rows.getString("id"));
                    item.setName(rows.getString("name"));
                    item.setBadge(rows.getString("badge"));
                    item.setTargetUser(rows.getString("target_user"));
                    item.setDescription(rows.getString("description"));
                    item.setAnchorPrice(money(rows.getBigDecimal("anchor_price")));
                    item.setDepositRate(money(rows.getBigDecimal("deposit_rate")));
                    item.setVisualLevel(rows.getString("visual_level"));
                    item.setDeliveryCycle(rows.getString("delivery_cycle"));
                    item.setSortOrder(rows.getInt("sort_order"));
                    item.setStatus(rows.getString("status"));
                    item.setUpdatedAt(localDateTime(rows.getTimestamp("updated_at")));
                    item.setIncludedItems(readTypedItems(connection, "service_package_items", "package_id", item.getId(), "INCLUDED"));
                    item.setBoundaries(readTypedItems(connection, "service_package_items", "package_id", item.getId(), "BOUNDARY"));
                    packages.add(item);
                }
            }
            return packages;
        });
    }

    @Override
    public void writeServicePackages(List<ServicePackage> packages) {
        withConnection(connection -> {
            for (ServicePackage item : safeList(packages)) {
                String sql = """
                        INSERT INTO service_packages (
                          id, name, badge, target_user, description, anchor_price, deposit_rate,
                          visual_level, delivery_cycle, sort_order, status, updated_at
                        )
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        ON DUPLICATE KEY UPDATE
                          name = VALUES(name),
                          badge = VALUES(badge),
                          target_user = VALUES(target_user),
                          description = VALUES(description),
                          anchor_price = VALUES(anchor_price),
                          deposit_rate = VALUES(deposit_rate),
                          visual_level = VALUES(visual_level),
                          delivery_cycle = VALUES(delivery_cycle),
                          sort_order = VALUES(sort_order),
                          status = VALUES(status),
                          updated_at = VALUES(updated_at)
                        """;
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, item.getId());
                    statement.setString(2, defaultText(item.getName(), "商业套餐"));
                    statement.setString(3, item.getBadge());
                    statement.setString(4, item.getTargetUser());
                    statement.setString(5, item.getDescription());
                    statement.setBigDecimal(6, money(item.getAnchorPrice()));
                    statement.setBigDecimal(7, money(item.getDepositRate()));
                    statement.setString(8, item.getVisualLevel());
                    statement.setString(9, item.getDeliveryCycle());
                    statement.setInt(10, item.getSortOrder());
                    statement.setString(11, defaultText(item.getStatus(), "ACTIVE"));
                    statement.setTimestamp(12, timestamp(defaultTime(item.getUpdatedAt())));
                    statement.executeUpdate();
                }
                replaceTypedItems(connection, "service_package_items", "package_id", item.getId(), "INCLUDED", safeList(item.getIncludedItems()));
                replaceTypedItems(connection, "service_package_items", "package_id", item.getId(), "BOUNDARY", safeList(item.getBoundaries()));
            }
            return null;
        });
    }

    @Override
    public List<SchoolRequirement> readSchoolRequirements() {
        return withConnection(connection -> {
            List<SchoolRequirement> requirements = new ArrayList<>();
            String sql = """
                    SELECT id, scenario, match_keyword, recommended_stack, recommended_package,
                           reply_script, sort_order, status, updated_at
                    FROM school_requirements
                    ORDER BY sort_order, updated_at DESC
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    SchoolRequirement item = new SchoolRequirement();
                    item.setId(rows.getString("id"));
                    item.setScenario(rows.getString("scenario"));
                    item.setMatchKeyword(rows.getString("match_keyword"));
                    item.setRecommendedStack(rows.getString("recommended_stack"));
                    item.setRecommendedPackage(rows.getString("recommended_package"));
                    item.setReplyScript(rows.getString("reply_script"));
                    item.setSortOrder(rows.getInt("sort_order"));
                    item.setStatus(rows.getString("status"));
                    item.setUpdatedAt(localDateTime(rows.getTimestamp("updated_at")));
                    item.setRequiredMaterials(readTypedItems(connection, "school_requirement_items", "requirement_id", item.getId(), "MATERIAL"));
                    item.setRiskWarnings(readTypedItems(connection, "school_requirement_items", "requirement_id", item.getId(), "RISK"));
                    requirements.add(item);
                }
            }
            return requirements;
        });
    }

    @Override
    public void writeSchoolRequirements(List<SchoolRequirement> requirements) {
        withConnection(connection -> {
            for (SchoolRequirement item : safeList(requirements)) {
                String sql = """
                        INSERT INTO school_requirements (
                          id, scenario, match_keyword, recommended_stack, recommended_package,
                          reply_script, sort_order, status, updated_at
                        )
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                        ON DUPLICATE KEY UPDATE
                          scenario = VALUES(scenario),
                          match_keyword = VALUES(match_keyword),
                          recommended_stack = VALUES(recommended_stack),
                          recommended_package = VALUES(recommended_package),
                          reply_script = VALUES(reply_script),
                          sort_order = VALUES(sort_order),
                          status = VALUES(status),
                          updated_at = VALUES(updated_at)
                        """;
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, item.getId());
                    statement.setString(2, defaultText(item.getScenario(), "学校要求场景"));
                    statement.setString(3, defaultText(item.getMatchKeyword(), ""));
                    statement.setString(4, item.getRecommendedStack());
                    statement.setString(5, item.getRecommendedPackage());
                    statement.setString(6, item.getReplyScript());
                    statement.setInt(7, item.getSortOrder());
                    statement.setString(8, defaultText(item.getStatus(), "ACTIVE"));
                    statement.setTimestamp(9, timestamp(defaultTime(item.getUpdatedAt())));
                    statement.executeUpdate();
                }
                replaceTypedItems(connection, "school_requirement_items", "requirement_id", item.getId(), "MATERIAL", safeList(item.getRequiredMaterials()));
                replaceTypedItems(connection, "school_requirement_items", "requirement_id", item.getId(), "RISK", safeList(item.getRiskWarnings()));
            }
            return null;
        });
    }
    @Override
    public List<BackupSnapshot> readBackupSnapshots() {
        return withConnection(connection -> {
            List<BackupSnapshot> snapshots = new ArrayList<>();
            String sql = """
                    SELECT id, snapshot_path, total_bytes, manifest_path, checksum,
                           verification_status, verified_at, created_by_name, note, created_at
                    FROM backup_snapshots
                    ORDER BY created_at DESC
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    BackupSnapshot snapshot = new BackupSnapshot();
                    snapshot.setId(rows.getString("id"));
                    snapshot.setSnapshotPath(rows.getString("snapshot_path"));
                    snapshot.setTotalBytes(rows.getLong("total_bytes"));
                    snapshot.setManifestPath(rows.getString("manifest_path"));
                    snapshot.setChecksum(rows.getString("checksum"));
                    snapshot.setVerificationStatus(rows.getString("verification_status"));
                    snapshot.setVerifiedAt(localDateTime(rows.getTimestamp("verified_at")));
                    snapshot.setCreatedBy(defaultText(rows.getString("created_by_name"), "管理员"));
                    snapshot.setNote(rows.getString("note"));
                    snapshot.setCreatedAt(localDateTime(rows.getTimestamp("created_at")));
                    snapshot.setFiles(readBackupFiles(connection, snapshot.getId()));
                    snapshots.add(snapshot);
                }
            }
            return snapshots;
        });
    }

    @Override
    public void writeBackupSnapshots(List<BackupSnapshot> snapshots) {
        withConnection(connection -> {
            for (BackupSnapshot snapshot : safeList(snapshots)) {
                String sql = """
                        INSERT INTO backup_snapshots (
                          id, snapshot_path, total_bytes, manifest_path, checksum,
                          verification_status, verified_at, created_by_admin_id, created_by_name, note, created_at
                        )
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        ON DUPLICATE KEY UPDATE
                          snapshot_path = VALUES(snapshot_path),
                          total_bytes = VALUES(total_bytes),
                          manifest_path = VALUES(manifest_path),
                          checksum = VALUES(checksum),
                          verification_status = VALUES(verification_status),
                          verified_at = VALUES(verified_at),
                          created_by_admin_id = VALUES(created_by_admin_id),
                          created_by_name = VALUES(created_by_name),
                          note = VALUES(note)
                        """;
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, snapshot.getId());
                    statement.setString(2, defaultText(snapshot.getSnapshotPath(), ""));
                    statement.setLong(3, Math.max(0L, snapshot.getTotalBytes()));
                    statement.setString(4, snapshot.getManifestPath());
                    statement.setString(5, snapshot.getChecksum());
                    statement.setString(6, defaultText(snapshot.getVerificationStatus(), "UNKNOWN"));
                    statement.setTimestamp(7, timestamp(snapshot.getVerifiedAt()));
                    statement.setString(8, adminIdOrNull(snapshot.getCreatedBy()));
                    statement.setString(9, defaultText(snapshot.getCreatedBy(), "管理员"));
                    statement.setString(10, snapshot.getNote());
                    statement.setTimestamp(11, timestamp(defaultTime(snapshot.getCreatedAt())));
                    statement.executeUpdate();
                }
                replaceBackupFiles(connection, snapshot.getId(), safeList(snapshot.getFiles()));
            }
            return null;
        });
    }

    @Override
    public List<TrafficEvent> readTrafficEvents() {
        return withConnection(connection -> {
            List<TrafficEvent> events = new ArrayList<>();
            String sql = """
                    SELECT id, session_id, event_type, page, target, source, detail, created_at
                    FROM traffic_events
                    ORDER BY created_at DESC
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    TrafficEvent event = new TrafficEvent();
                    event.setId(rows.getString("id"));
                    event.setSessionId(rows.getString("session_id"));
                    event.setEventType(rows.getString("event_type"));
                    event.setPage(rows.getString("page"));
                    event.setTarget(rows.getString("target"));
                    event.setSource(rows.getString("source"));
                    event.setDetail(rows.getString("detail"));
                    event.setCreatedAt(localDateTime(rows.getTimestamp("created_at")));
                    events.add(event);
                }
            }
            return events;
        });
    }

    @Override
    public void writeTrafficEvents(List<TrafficEvent> events) {
        withConnection(connection -> {
            for (TrafficEvent event : safeList(events)) {
                String sql = """
                        INSERT INTO traffic_events (
                          id, session_id, event_type, page, target, source, detail, created_at
                        )
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                        ON DUPLICATE KEY UPDATE
                          session_id = VALUES(session_id),
                          event_type = VALUES(event_type),
                          page = VALUES(page),
                          target = VALUES(target),
                          source = VALUES(source),
                          detail = VALUES(detail)
                        """;
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, event.getId());
                    statement.setString(2, defaultText(event.getSessionId(), "anonymous"));
                    statement.setString(3, defaultText(event.getEventType(), "PAGE_VIEW"));
                    statement.setString(4, defaultText(event.getPage(), "unknown"));
                    statement.setString(5, event.getTarget());
                    statement.setString(6, event.getSource());
                    statement.setString(7, event.getDetail());
                    statement.setTimestamp(8, timestamp(defaultTime(event.getCreatedAt())));
                    statement.executeUpdate();
                }
            }
            return null;
        });
    }

    public void updateRefundWithVersion(Refund refund) {
        withConnection(connection -> {
            String sql = """
                    UPDATE refunds SET
                      approved_amount = ?,
                      status = ?,
                      reviewed_by_name = ?,
                      reviewed_at = ?,
                      version = (version + 1)
                    WHERE id = ? AND version = ?
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setBigDecimal(1, money(refund.getApprovedAmount()));
                statement.setString(2, refund.getStatus());
                statement.setString(3, refund.getReviewedBy());
                statement.setTimestamp(4, timestamp(refund.getReviewedAt()));
                statement.setString(5, refund.getId());
                statement.setLong(6, refund.getVersion());
                int updated = statement.executeUpdate();
                if (updated == 0) {
                    throw new OptimisticLockException("Refund", refund.getId(), refund.getVersion());
                }
            }
            return null;
        });
    }

    public void updateTicketWithVersion(AfterSalesTicket ticket) {
        withConnection(connection -> {
            String sql = """
                    UPDATE after_sales_tickets SET
                      status = ?,
                      handler_name = ?,
                      resolution = ?,
                      updated_at = NOW(),
                      resolved_at = ?,
                      version = (version + 1)
                    WHERE id = ? AND version = ?
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, ticket.getStatus());
                statement.setString(2, ticket.getHandler());
                statement.setString(3, ticket.getResolution());
                statement.setTimestamp(4, timestamp(ticket.getResolvedAt()));
                statement.setString(5, ticket.getId());
                statement.setLong(6, ticket.getVersion());
                int updated = statement.executeUpdate();
                if (updated == 0) {
                    throw new OptimisticLockException("AfterSalesTicket", ticket.getId(), ticket.getVersion());
                }
            }
            return null;
        });
    }

    public void updateLeadWithVersion(Lead lead) {
        withConnection(connection -> {
            String contact = defaultText(lead.getContact(), "");
            String sql = """
                    UPDATE leads SET
                      title = ?,
                      summary = ?,
                      status = ?,
                      owner_admin_id = ?,
                      complexity = ?,
                      quality_score = ?,
                      quality_level = ?,
                      updated_at = NOW(),
                      version = (version + 1)
                    WHERE id = ? AND version = ?
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, lead.getTitle());
                statement.setString(2, lead.getSummary());
                statement.setString(3, lead.getStatus() == null ? "NEW" : lead.getStatus().name());
                statement.setString(4, lead.getOwner());
                statement.setString(5, lead.getComplexity());
                statement.setInt(6, lead.getQualityScore());
                statement.setString(7, lead.getQualityLevel());
                statement.setString(8, lead.getId());
                statement.setLong(9, lead.getVersion());
                int updated = statement.executeUpdate();
                if (updated == 0) {
                    throw new OptimisticLockException("Lead", lead.getId(), lead.getVersion());
                }
            }
            return null;
        });
    }

    public void updatePaymentWithVersion(Payment payment) {
        withConnection(connection -> {
            String sql = """
                    UPDATE payments SET
                      status = ?,
                      transaction_no = ?,
                      callback_payload = ?,
                      paid_at = ?,
                      version = (version + 1)
                    WHERE id = ? AND version = ?
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, payment.getStatus() == null ? "PENDING" : payment.getStatus().name());
                statement.setString(2, payment.getTransactionNo());
                statement.setString(3, payment.getCallbackPayload());
                statement.setTimestamp(4, timestamp(payment.getPaidAt()));
                statement.setString(5, payment.getId());
                statement.setLong(6, payment.getVersion());
                int updated = statement.executeUpdate();
                if (updated == 0) {
                    throw new OptimisticLockException("Payment", payment.getId(), payment.getVersion());
                }
            }
            return null;
        });
    }

    public void updateOrderWithVersion(ServiceOrder order) {
        withConnection(connection -> {
            String contact = defaultText(order.getCustomerContact(), "");
            String sql = """
                    UPDATE service_orders SET
                      title = ?,
                      customer_contact_hash = ?,
                      customer_contact_masked = ?,
                      customer_contact_encrypted = ?,
                      total_amount = ?,
                      paid_amount = ?,
                      unpaid_amount = ?,
                      status = ?,
                      current_stage = ?,
                      progress_percent = ?,
                      delivery_deadline = ?,
                      updated_at = NOW(),
                      version = (version + 1)
                    WHERE id = ? AND version = ?
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, order.getTitle());
                statement.setString(2, contact.isBlank() ? null : sha256(contact.toLowerCase(Locale.ROOT)));
                statement.setString(3, PrivacySanitizer.maskContact(contact));
                statement.setBytes(4, encryptContact(contact));
                statement.setBigDecimal(5, money(order.getTotalAmount()));
                statement.setBigDecimal(6, money(order.getPaidAmount()));
                statement.setBigDecimal(7, money(order.getUnpaidAmount()));
                statement.setString(8, order.getStatus() == null ? "REQUIREMENT_CONFIRMING" : order.getStatus().name());
                statement.setString(9, defaultText(order.getCurrentStage(), "需求确认"));
                statement.setInt(10, order.getProgressPercent());
                statement.setTimestamp(11, timestamp(order.getDeliveryDeadline()));
                statement.setString(12, order.getId());
                statement.setLong(13, order.getVersion());
                int updated = statement.executeUpdate();
                if (updated == 0) {
                    throw new OptimisticLockException("ServiceOrder", order.getId(), order.getVersion());
                }
            }
            replaceOrderMilestones(connection, order.getId(), safeList(order.getMilestones()));
            return null;
        });
    }

    private Connection connection() throws SQLException {
        return dataSource.getConnection();
    }

    private <T> T withConnection(SqlWork<T> work) {
        Connection existing = transactionConnection.get();
        if (existing != null) {
            try {
                return work.run(existing);
            } catch (SQLException exception) {
                throw new IllegalStateException("MySQL 持久化操作失败", exception);
            }
        }
        try (Connection connection = connection()) {
            return work.run(connection);
        } catch (SQLException exception) {
            throw new IllegalStateException("MySQL 持久化操作失败", exception);
        }
    }

    private void rollbackQuietly(Connection connection) {
        try {
            connection.rollback();
        } catch (SQLException ignored) {
        }
    }

    private List<String> readPermissions(Connection connection, String role) throws SQLException {
        List<String> permissions = new ArrayList<>();
        String sql = """
                SELECT p.code
                FROM admin_permissions p
                JOIN admin_role_permissions rp ON rp.permission_id = p.id
                JOIN admin_roles r ON r.id = rp.role_id
                WHERE r.code = ?
                ORDER BY p.code
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, role);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    permissions.add(rows.getString("code"));
                }
            }
        }
        return permissions;
    }

    private void upsertRole(Connection connection, String roleId, String code, String name) throws SQLException {
        String sql = """
                INSERT INTO admin_roles (id, code, name, description, status)
                VALUES (?, ?, ?, ?, 'ACTIVE')
                ON DUPLICATE KEY UPDATE name = VALUES(name), status = 'ACTIVE'
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, roleId);
            statement.setString(2, code);
            statement.setString(3, name);
            statement.setString(4, name);
            statement.executeUpdate();
        }
    }

    private void upsertRolePermissions(Connection connection, String roleId, List<String> permissions) throws SQLException {
        try (PreparedStatement delete = connection.prepareStatement("DELETE FROM admin_role_permissions WHERE role_id = ?")) {
            delete.setString(1, roleId);
            delete.executeUpdate();
        }
        for (String permission : permissions) {
            String permissionId = permissionId(permission);
            upsertPermission(connection, permissionId, permission);
            try (PreparedStatement insert = connection.prepareStatement("INSERT IGNORE INTO admin_role_permissions (role_id, permission_id) VALUES (?, ?)")) {
                insert.setString(1, roleId);
                insert.setString(2, permissionId);
                insert.executeUpdate();
            }
        }
    }

    private void upsertPermission(Connection connection, String permissionId, String code) throws SQLException {
        String sql = """
                INSERT INTO admin_permissions (id, code, name, description)
                VALUES (?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE name = VALUES(name), description = VALUES(description)
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, permissionId);
            statement.setString(2, code);
            statement.setString(3, code);
            statement.setString(4, code);
            statement.executeUpdate();
        }
    }

    private List<String> readLeadItems(Connection connection, String table, String column, String leadId) throws SQLException {
        List<String> items = new ArrayList<>();
        String sql = "SELECT " + column + " FROM " + table + " WHERE lead_id = ? ORDER BY sort_order, id";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, leadId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    items.add(rows.getString(column));
                }
            }
        }
        return items;
    }

    private void replaceLeadItems(Connection connection, String table, String column, String leadId, List<String> items) throws SQLException {
        try (PreparedStatement delete = connection.prepareStatement("DELETE FROM " + table + " WHERE lead_id = ?")) {
            delete.setString(1, leadId);
            delete.executeUpdate();
        }
        String insertSql = "INSERT INTO " + table + " (lead_id, " + column + ", sort_order) VALUES (?, ?, ?)";
        int sortOrder = 0;
        for (String item : items) {
            if (item == null || item.isBlank()) {
                continue;
            }
            try (PreparedStatement insert = connection.prepareStatement(insertSql)) {
                insert.setString(1, leadId);
                insert.setString(2, item);
                insert.setInt(3, sortOrder);
                insert.executeUpdate();
            }
            sortOrder += 1;
        }
    }

    private List<String> readLeadLogs(Connection connection, String leadId) throws SQLException {
        List<String> logs = new ArrayList<>();
        String sql = "SELECT content FROM lead_communication_logs WHERE lead_id = ? ORDER BY created_at";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, leadId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    logs.add(rows.getString("content"));
                }
            }
        }
        return logs;
    }

    private void replaceLeadLogs(Connection connection, String leadId, List<String> logs) throws SQLException {
        try (PreparedStatement delete = connection.prepareStatement("DELETE FROM lead_communication_logs WHERE lead_id = ?")) {
            delete.setString(1, leadId);
            delete.executeUpdate();
        }
        String sql = "INSERT INTO lead_communication_logs (id, lead_id, channel, content, created_at) VALUES (?, ?, 'NOTE', ?, ?)";
        for (String log : logs) {
            if (log == null || log.isBlank()) {
                continue;
            }
            try (PreparedStatement insert = connection.prepareStatement(sql)) {
                insert.setString(1, IdGenerator.next("LOG"));
                insert.setString(2, leadId);
                insert.setString(3, log);
                insert.setTimestamp(4, timestamp(LocalDateTime.now()));
                insert.executeUpdate();
            }
        }
    }

    private String readInternalWorkOrder(Connection connection, String leadId) throws SQLException {
        String sql = "SELECT raw_content FROM internal_work_orders WHERE lead_id = ? ORDER BY version DESC, created_at DESC LIMIT 1";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, leadId);
            try (ResultSet rows = statement.executeQuery()) {
                if (rows.next()) {
                    return rows.getString("raw_content");
                }
            }
        }
        return null;
    }

    private void replaceInternalWorkOrder(Connection connection, Lead lead) throws SQLException {
        try (PreparedStatement delete = connection.prepareStatement("DELETE FROM internal_work_orders WHERE lead_id = ? AND order_id IS NULL")) {
            delete.setString(1, lead.getId());
            delete.executeUpdate();
        }
        if (lead.getInternalWorkOrder() == null || lead.getInternalWorkOrder().isBlank()) {
            return;
        }
        String sql = """
                INSERT INTO internal_work_orders (id, lead_id, title, raw_content, version, created_at)
                VALUES (?, ?, ?, ?, 1, ?)
                """;
        try (PreparedStatement insert = connection.prepareStatement(sql)) {
            insert.setString(1, IdGenerator.next("WORK"));
            insert.setString(2, lead.getId());
            insert.setString(3, defaultText(lead.getTitle(), "内部需求单"));
            insert.setString(4, lead.getInternalWorkOrder());
            insert.setTimestamp(5, timestamp(defaultTime(lead.getUpdatedAt())));
            insert.executeUpdate();
        }
    }

    private List<String> readQuoteItems(Connection connection, String table, String quoteId) throws SQLException {
        List<String> items = new ArrayList<>();
        String sql = "SELECT content FROM " + table + " WHERE quote_id = ? ORDER BY sort_order, id";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, quoteId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    items.add(rows.getString("content"));
                }
            }
        }
        return items;
    }

    private void replaceQuoteItems(Connection connection, String table, String quoteId, List<String> items) throws SQLException {
        try (PreparedStatement delete = connection.prepareStatement("DELETE FROM " + table + " WHERE quote_id = ?")) {
            delete.setString(1, quoteId);
            delete.executeUpdate();
        }
        String sql = "INSERT INTO " + table + " (quote_id, content, sort_order) VALUES (?, ?, ?)";
        int sortOrder = 0;
        for (String item : items) {
            if (item == null || item.isBlank()) {
                continue;
            }
            try (PreparedStatement insert = connection.prepareStatement(sql)) {
                insert.setString(1, quoteId);
                insert.setString(2, item);
                insert.setInt(3, sortOrder);
                insert.executeUpdate();
            }
            sortOrder += 1;
        }
    }

    private List<String> readChildItems(Connection connection, String table, String ownerColumn, String valueColumn, String ownerId) throws SQLException {
        List<String> items = new ArrayList<>();
        String sql = "SELECT " + valueColumn + " FROM " + table + " WHERE " + ownerColumn + " = ? ORDER BY sort_order, id";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, ownerId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    items.add(rows.getString(valueColumn));
                }
            }
        }
        return items;
    }

    private void replaceChildItems(Connection connection, String table, String ownerColumn, String valueColumn, String ownerId, List<String> items) throws SQLException {
        try (PreparedStatement delete = connection.prepareStatement("DELETE FROM " + table + " WHERE " + ownerColumn + " = ?")) {
            delete.setString(1, ownerId);
            delete.executeUpdate();
        }
        String sql = "INSERT INTO " + table + " (" + ownerColumn + ", " + valueColumn + ", sort_order) VALUES (?, ?, ?)";
        int sortOrder = 0;
        for (String item : items) {
            if (item == null || item.isBlank()) {
                continue;
            }
            try (PreparedStatement insert = connection.prepareStatement(sql)) {
                insert.setString(1, ownerId);
                insert.setString(2, item);
                insert.setInt(3, sortOrder);
                insert.executeUpdate();
            }
            sortOrder += 1;
        }
    }

    private List<String> readTypedItems(Connection connection, String table, String ownerColumn, String ownerId, String itemType) throws SQLException {
        List<String> items = new ArrayList<>();
        String sql = "SELECT content FROM " + table + " WHERE " + ownerColumn + " = ? AND item_type = ? ORDER BY sort_order, id";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, ownerId);
            statement.setString(2, itemType);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    items.add(rows.getString("content"));
                }
            }
        }
        return items;
    }

    private void replaceTypedItems(Connection connection, String table, String ownerColumn, String ownerId, String itemType, List<String> items) throws SQLException {
        try (PreparedStatement delete = connection.prepareStatement("DELETE FROM " + table + " WHERE " + ownerColumn + " = ? AND item_type = ?")) {
            delete.setString(1, ownerId);
            delete.setString(2, itemType);
            delete.executeUpdate();
        }
        String sql = "INSERT INTO " + table + " (" + ownerColumn + ", item_type, content, sort_order) VALUES (?, ?, ?, ?)";
        int sortOrder = 0;
        for (String item : items) {
            if (item == null || item.isBlank()) {
                continue;
            }
            try (PreparedStatement insert = connection.prepareStatement(sql)) {
                insert.setString(1, ownerId);
                insert.setString(2, itemType);
                insert.setString(3, item);
                insert.setInt(4, sortOrder);
                insert.executeUpdate();
            }
            sortOrder += 1;
        }
    }

    private List<String> readBackupFiles(Connection connection, String snapshotId) throws SQLException {
        List<String> files = new ArrayList<>();
        String sql = "SELECT file_name FROM backup_snapshot_files WHERE backup_snapshot_id = ? ORDER BY id";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, snapshotId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    files.add(rows.getString("file_name"));
                }
            }
        }
        return files;
    }

    private void replaceBackupFiles(Connection connection, String snapshotId, List<String> files) throws SQLException {
        try (PreparedStatement delete = connection.prepareStatement("DELETE FROM backup_snapshot_files WHERE backup_snapshot_id = ?")) {
            delete.setString(1, snapshotId);
            delete.executeUpdate();
        }
        String sql = "INSERT INTO backup_snapshot_files (backup_snapshot_id, file_name, bytes, checksum_sha256) VALUES (?, ?, 0, ?)";
        for (String file : files) {
            if (file == null || file.isBlank()) {
                continue;
            }
            try (PreparedStatement insert = connection.prepareStatement(sql)) {
                insert.setString(1, snapshotId);
                insert.setString(2, file);
                insert.setString(3, sha256(file));
                insert.executeUpdate();
            }
        }
    }

    private List<String> readOrderMilestones(Connection connection, String orderId) throws SQLException {
        List<String> milestones = new ArrayList<>();
        String sql = "SELECT milestone_name FROM order_milestones WHERE order_id = ? ORDER BY sort_order, id";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, orderId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    milestones.add(rows.getString("milestone_name"));
                }
            }
        }
        return milestones;
    }

    private void replaceOrderMilestones(Connection connection, String orderId, List<String> milestones) throws SQLException {
        try (PreparedStatement delete = connection.prepareStatement("DELETE FROM order_milestones WHERE order_id = ?")) {
            delete.setString(1, orderId);
            delete.executeUpdate();
        }
        String sql = "INSERT INTO order_milestones (order_id, milestone_name, sort_order) VALUES (?, ?, ?)";
        int sortOrder = 0;
        for (String milestone : milestones) {
            if (milestone == null || milestone.isBlank()) {
                continue;
            }
            try (PreparedStatement insert = connection.prepareStatement(sql)) {
                insert.setString(1, orderId);
                insert.setString(2, milestone);
                insert.setInt(3, sortOrder);
                insert.executeUpdate();
            }
            sortOrder += 1;
        }
    }

    private String adminIdOrNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.startsWith("USR-") ? value : null;
    }

    private String studentIdOrNull(String value) {
        if (value == null || value.isBlank() || value.startsWith("STU-TOKEN-")) {
            return null;
        }
        return value.startsWith("STU-") ? value : null;
    }

    private String rawOrMasked(byte[] raw, String masked) {
        if (raw != null && raw.length > 0) {
            return decryptContact(raw);
        }
        return masked;
    }

    private LeadStatus leadStatus(String status) {
        try {
            return status == null || status.isBlank() ? LeadStatus.NEW : LeadStatus.valueOf(status);
        } catch (IllegalArgumentException exception) {
            return LeadStatus.NEW;
        }
    }

    private OrderStatus orderStatus(String status) {
        try {
            return status == null || status.isBlank() ? OrderStatus.REQUIREMENT_CONFIRMING : OrderStatus.valueOf(status);
        } catch (IllegalArgumentException exception) {
            return OrderStatus.REQUIREMENT_CONFIRMING;
        }
    }

    private PaymentStatus paymentStatus(String status) {
        try {
            return status == null || status.isBlank() ? PaymentStatus.PENDING : PaymentStatus.valueOf(status);
        } catch (IllegalArgumentException exception) {
            return PaymentStatus.PENDING;
        }
    }

    private BigDecimal money(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private LocalDateTime localDateTime(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toLocalDateTime();
    }

    private Timestamp timestamp(LocalDateTime time) {
        return time == null ? null : Timestamp.valueOf(time);
    }

    private LocalDateTime defaultTime(LocalDateTime time) {
        return time == null ? LocalDateTime.now() : time;
    }

    private String defaultText(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private String roleId(String role) {
        return "ROLE-" + normalizedId(role);
    }

    private String permissionId(String permission) {
        if ("*".equals(permission)) {
            return "PERM-WILDCARD";
        }
        return "PERM-" + normalizedId(permission);
    }

    private String normalizedId(String value) {
        String normalized = defaultText(value, "UNKNOWN")
                .toUpperCase(Locale.ROOT)
                .replaceAll("[^A-Z0-9]+", "-")
                .replaceAll("(^-+|-+$)", "");
        return normalized.length() > 34 ? normalized.substring(0, 34) : normalized;
    }

    @Override
    public void writePaymentCallback(String paymentId, String transactionNo, BigDecimal amount, String result, String payloadMasked, LocalDateTime receivedAt) {
        withConnection(connection -> {
            String sql = """
                    INSERT INTO payment_callbacks (id, payment_id, transaction_no, amount, result, payload_masked, received_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, IdGenerator.next("CB"));
                statement.setString(2, paymentId);
                statement.setString(3, transactionNo);
                statement.setBigDecimal(4, amount);
                statement.setString(5, result);
                statement.setString(6, payloadMasked);
                statement.setTimestamp(7, timestamp(receivedAt));
                statement.executeUpdate();
            }
            return null;
        });
    }

    @Override
    public void writeOrderStatusEvent(String orderId, String fromStatus, String toStatus, String operatorAdminId) {
        withConnection(connection -> {
            String sql = """
                    INSERT INTO order_status_events (id, order_id, from_status, to_status, operator_admin_id, created_at)
                    VALUES (?, ?, ?, ?, ?, NOW())
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, IdGenerator.next("EVT"));
                statement.setString(2, orderId);
                statement.setString(3, fromStatus);
                statement.setString(4, toStatus);
                statement.setString(5, operatorAdminId);
                statement.executeUpdate();
            }
            return null;
        });
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("当前运行环境不支持 SHA-256", exception);
        }
    }

    /**
     * 更新支付状态（单实体乐观锁更新）
     *
     * @param paymentId 支付ID
     * @param expectedVersion 期望的版本号
     * @param status 新状态
     * @param transactionNo 交易号
     * @param paidAt 支付时间
     * @throws OptimisticLockException 当版本冲突时
     */
    public void updatePaymentStatus(String paymentId, Long expectedVersion, PaymentStatus status,
                                     String transactionNo, LocalDateTime paidAt) {
        String sql = """
            UPDATE payments
            SET status = ?,
                transaction_no = ?,
                paid_at = ?,
                version = (version + 1)
            WHERE id = ? AND version = ?
            """;

        updateWithOptimisticLock("Payment", paymentId, expectedVersion, sql, statement -> {
            statement.setString(1, status.name());
            statement.setString(2, transactionNo);
            statement.setTimestamp(3, timestamp(paidAt));
        });
    }

    /**
     * 更新订单已支付金额（单实体乐观锁更新）
     *
     * @param orderId 订单ID
     * @param expectedVersion 期望的版本号
     * @param paidAmount 新的已支付金额
     * @param unpaidAmount 新的未支付金额
     * @throws OptimisticLockException 当版本冲突时
     */
    public void updateOrderPayment(String orderId, Long expectedVersion,
                                    BigDecimal paidAmount, BigDecimal unpaidAmount) {
        String sql = """
            UPDATE service_orders
            SET paid_amount = ?,
                unpaid_amount = ?,
                version = (version + 1)
            WHERE id = ? AND version = ?
            """;

        updateWithOptimisticLock("ServiceOrder", orderId, expectedVersion, sql, statement -> {
            statement.setBigDecimal(1, paidAmount);
            statement.setBigDecimal(2, unpaidAmount);
        });
    }

    /**
     * 更新订单状态和进度（单实体乐观锁更新）
     */
    public void updateOrderStatusAndProgress(String orderId, Long expectedVersion, OrderStatus newStatus,
                                              String currentStage, int progressPercent) {
        String sql = """
            UPDATE service_orders
            SET status = ?,
                current_stage = ?,
                progress_percent = ?,
                version = (version + 1)
            WHERE id = ? AND version = ?
            """;

        updateWithOptimisticLock("ServiceOrder", orderId, expectedVersion, sql, statement -> {
            statement.setString(1, newStatus.name());
            statement.setString(2, currentStage);
            statement.setInt(3, progressPercent);
        });
    }

    /**
     * 更新订单状态（单实体乐观锁更新）
     */
    public void updateOrderStatus(String orderId, Long expectedVersion, OrderStatus newStatus) {
        String sql = """
            UPDATE service_orders
            SET status = ?,
                version = (version + 1)
            WHERE id = ? AND version = ?
            """;

        updateWithOptimisticLock("ServiceOrder", orderId, expectedVersion, sql, statement -> {
            statement.setString(1, newStatus.name());
        });
    }

    /**
     * 更新线索状态（单实体乐观锁更新）
     */
    public void updateLeadStatus(String leadId, Long expectedVersion, LeadStatus newStatus) {
        String sql = """
            UPDATE leads
            SET status = ?,
                version = (version + 1)
            WHERE id = ? AND version = ?
            """;

        updateWithOptimisticLock("Lead", leadId, expectedVersion, sql, statement -> {
            statement.setString(1, newStatus.name());
        });
    }

    /**
     * 更新退款审核结果（单实体乐观锁更新）
     */
    public void updateRefundReview(String refundId, Long expectedVersion, String status,
                                    BigDecimal approvedAmount, String reviewedByAdminId) {
        // 查询审核人姓名用于显示
        String reviewedByName = null;
        if (reviewedByAdminId != null && reviewedByAdminId.startsWith("USR-")) {
            AdminUser reviewer = readAdminUserByTokenHash(null);
            List<AdminUser> users = readAdminUsers();
            for (AdminUser user : users) {
                if (reviewedByAdminId.equals(user.getId())) {
                    reviewedByName = user.getName();
                    break;
                }
            }
        }

        String sql = """
            UPDATE refunds
            SET status = ?,
                approved_amount = ?,
                reviewed_by_admin_id = ?,
                reviewed_by_name = ?,
                reviewed_at = NOW(),
                version = (version + 1)
            WHERE id = ? AND version = ?
            """;

        String finalReviewedByName = reviewedByName;
        updateWithOptimisticLock("Refund", refundId, expectedVersion, sql, statement -> {
            statement.setString(1, status);
            statement.setBigDecimal(2, approvedAmount);
            statement.setString(3, reviewedByAdminId);
            statement.setString(4, finalReviewedByName);
        });
    }

    /**
     * 追加单条沟通日志到线索（不触发全表重写）
     */
    public void appendLeadLog(String leadId, String logContent) {
        withConnection(connection -> {
            // 1. 插入日志记录
            String insertLog = """
                INSERT INTO lead_communication_logs (id, lead_id, channel, content, created_at)
                VALUES (?, ?, 'NOTE', ?, NOW())
                """;
            try (PreparedStatement stmt = connection.prepareStatement(insertLog)) {
                stmt.setString(1, IdGenerator.next("LOG"));
                stmt.setString(2, leadId);
                stmt.setString(3, logContent);
                stmt.executeUpdate();
            }

            // 2. 更新线索的updated_at时间戳（不涨version，因为日志追加不算业务字段变更）
            String updateLead = "UPDATE leads SET updated_at = NOW() WHERE id = ?";
            try (PreparedStatement stmt = connection.prepareStatement(updateLead)) {
                stmt.setString(1, leadId);
                int updated = stmt.executeUpdate();
                if (updated == 0) {
                    throw new com.bishe.platform.common.NotFoundException("线索不存在");
                }
            }
            return null;
        });
    }

    @Override
    public IdempotencyService.IdempotencyRecord readIdempotencyKey(String scope, String keyHash) {
        return withConnection(connection -> {
            String sql = """
                    SELECT scope, key_hash, request_hash, resource_type, resource_id, created_at, expires_at
                    FROM idempotency_keys
                    WHERE scope = ? AND key_hash = ? AND expires_at > NOW()
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, scope);
                statement.setString(2, keyHash);
                try (ResultSet rs = statement.executeQuery()) {
                    if (rs.next()) {
                        return new IdempotencyService.IdempotencyRecord(
                            rs.getString("scope"),
                            rs.getString("key_hash"),
                            rs.getString("request_hash"),
                            rs.getString("resource_type"),
                            rs.getString("resource_id"),
                            localDateTime(rs.getTimestamp("created_at")),
                            localDateTime(rs.getTimestamp("expires_at"))
                        );
                    }
                }
            }
            return null;
        });
    }

    @Override
    public void writeIdempotencyKey(IdempotencyService.IdempotencyRecord record) {
        withConnection(connection -> {
            String sql = """
                    INSERT INTO idempotency_keys (scope, key_hash, request_hash, resource_type, resource_id, created_at, expires_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    ON DUPLICATE KEY UPDATE
                      request_hash = VALUES(request_hash),
                      resource_type = VALUES(resource_type),
                      resource_id = VALUES(resource_id),
                      created_at = VALUES(created_at),
                      expires_at = VALUES(expires_at)
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, record.scope());
                statement.setString(2, record.keyHash());
                statement.setString(3, record.requestHash());
                statement.setString(4, record.resourceType());
                statement.setString(5, record.resourceId());
                statement.setTimestamp(6, timestamp(record.createdAt()));
                statement.setTimestamp(7, timestamp(record.expiresAt()));
                statement.executeUpdate();
            }
            return null;
        });
    }

    private <T> List<T> safeList(List<T> list) {
        return list == null ? List.of() : list;
    }

    /**
     * 单实体乐观锁更新
     *
     * @param entityType 实体类型（用于异常消息）
     * @param entityId 实体ID
     * @param expectedVersion 期望的版本号
     * @param updateSql UPDATE语句，必须包含WHERE id = ? AND version = ?
     * @param parameterSetter 设置SQL参数的回调（不包括id和version，这两个由本方法自动设置）
     * @throws OptimisticLockException 当更新影响行数为0时（版本冲突或记录不存在）
     */
    private void updateWithOptimisticLock(
            String entityType,
            String entityId,
            Long expectedVersion,
            String updateSql,
            SqlParameterSetter parameterSetter) {
        withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(updateSql)) {
                // 先设置业务字段
                parameterSetter.setParameters(statement);
                // 最后设置WHERE条件: id和version
                int paramCount = statement.getParameterMetaData().getParameterCount();
                statement.setString(paramCount - 1, entityId);
                statement.setLong(paramCount, expectedVersion);

                int rowsAffected = statement.executeUpdate();
                if (rowsAffected == 0) {
                    throw new OptimisticLockException(entityType, entityId, expectedVersion);
                }
            } catch (SQLException e) {
                throw new IllegalStateException("乐观锁更新失败", e);
            }
            return null;
        });
    }

    @FunctionalInterface
    private interface SqlParameterSetter {
        void setParameters(PreparedStatement statement) throws SQLException;
    }

    @FunctionalInterface
    private interface SqlWork<T> {
        T run(Connection connection) throws SQLException;
    }
}
