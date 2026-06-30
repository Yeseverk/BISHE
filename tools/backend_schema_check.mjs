import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';

const schemaPath = resolve('web/src/main/resources/db/migration/V1__create_bishe_platform_schema.sql');
const seedPath = resolve('web/src/main/resources/db/migration/V2__seed_roles_permissions.sql');
const actorNamesPath = resolve('web/src/main/resources/db/migration/V3__add_human_actor_names.sql');
const backupCreatorPath = resolve('web/src/main/resources/db/migration/V4__add_backup_creator_name.sql');
const businessVersionsPath = resolve('web/src/main/resources/db/migration/V5__add_business_versions.sql');
const storeInterfacePath = resolve('web/src/main/java/com/bishe/platform/service/PlatformStore.java');
const jdbcStorePath = resolve('web/src/main/java/com/bishe/platform/service/JdbcPlatformStore.java');
const appPropertiesPath = resolve('web/src/main/java/com/bishe/platform/config/AppProperties.java');
const paymentServicePath = resolve('web/src/main/java/com/bishe/platform/service/PaymentService.java');
const leadServicePath = resolve('web/src/main/java/com/bishe/platform/service/LeadService.java');
const orderServicePath = resolve('web/src/main/java/com/bishe/platform/service/OrderService.java');
const operationsServicePath = resolve('web/src/main/java/com/bishe/platform/service/OperationsService.java');
const migrationServicePath = resolve('web/src/main/java/com/bishe/platform/service/JsonToMysqlMigrationService.java');
const adminControllerPath = resolve('web/src/main/java/com/bishe/platform/controller/AdminController.java');
const mutableModelPaths = [
  resolve('web/src/main/java/com/bishe/platform/model/Lead.java'),
  resolve('web/src/main/java/com/bishe/platform/model/Quote.java'),
  resolve('web/src/main/java/com/bishe/platform/model/ServiceOrder.java'),
  resolve('web/src/main/java/com/bishe/platform/model/Payment.java'),
  resolve('web/src/main/java/com/bishe/platform/model/Refund.java'),
  resolve('web/src/main/java/com/bishe/platform/model/DeliverableFile.java'),
  resolve('web/src/main/java/com/bishe/platform/model/AfterSalesTicket.java'),
  resolve('web/src/main/java/com/bishe/platform/model/StudentAccount.java')
];
const schema = readFileSync(schemaPath, 'utf8');
const seed = readFileSync(seedPath, 'utf8');
const actorNames = readFileSync(actorNamesPath, 'utf8');
const backupCreator = readFileSync(backupCreatorPath, 'utf8');
const businessVersions = readFileSync(businessVersionsPath, 'utf8');
const storeInterface = readFileSync(storeInterfacePath, 'utf8');
const jdbcStore = readFileSync(jdbcStorePath, 'utf8');
const appProperties = readFileSync(appPropertiesPath, 'utf8');
const paymentService = readFileSync(paymentServicePath, 'utf8');
const leadService = readFileSync(leadServicePath, 'utf8');
const orderService = readFileSync(orderServicePath, 'utf8');
const operationsService = readFileSync(operationsServicePath, 'utf8');
const migrationService = readFileSync(migrationServicePath, 'utf8');
const adminController = readFileSync(adminControllerPath, 'utf8');
const mutableModels = mutableModelPaths.map((path) => ({ path, source: readFileSync(path, 'utf8') }));
const allMigrations = `${schema}\n${actorNames}\n${backupCreator}\n${businessVersions}`;
const normalized = allMigrations.replace(/\s+/g, ' ').toLowerCase();

function assert(condition, message) {
  if (!condition) {
    throw new Error(message);
  }
}

function hasPublicMethod(source, method) {
  return new RegExp(`public\\s+(?:synchronized\\s+)?[\\w<>?,\\s]+\\s+${method}\\s*\\(`).test(source);
}

const requiredTables = [
  'admin_roles',
  'admin_permissions',
  'admin_role_permissions',
  'admin_users',
  'student_accounts',
  'leads',
  'lead_modules',
  'lead_deliverables',
  'lead_risk_tags',
  'internal_work_orders',
  'lead_communication_logs',
  'quotes',
  'quote_scope_items',
  'quote_pricing_notes',
  'service_orders',
  'order_milestones',
  'order_status_events',
  'payments',
  'payment_callbacks',
  'refunds',
  'deliverable_files',
  'after_sales_tickets',
  'project_templates',
  'project_template_modules',
  'quote_rules',
  'style_presets',
  'style_preset_palette',
  'service_packages',
  'service_package_items',
  'school_requirements',
  'school_requirement_items',
  'content_blocks',
  'operation_logs',
  'notification_items',
  'traffic_events',
  'backup_snapshots',
  'backup_snapshot_files'
];

for (const table of requiredTables) {
  assert(normalized.includes(`create table ${table} `), `missing table: ${table}`);
}

const requiredRelations = [
  'foreign key (lead_id) references leads(id)',
  'foreign key (quote_id) references quotes(id)',
  'foreign key (order_id) references service_orders(id)',
  'foreign key (payment_id) references payments(id)',
  'foreign key (student_account_id) references student_accounts(id)',
  'foreign key (role_id) references admin_roles(id)',
  'foreign key (permission_id) references admin_permissions(id)'
];

for (const relation of requiredRelations) {
  assert(normalized.includes(relation), `missing relation: ${relation}`);
}

const requiredConstraints = [
  'unique key uk_service_orders_lead_quote',
  'unique key uk_payments_client_request',
  'unique key uk_payments_transaction_no',
  'check (deposit_amount + final_amount = total_amount)',
  'check (request_amount > 0 and approved_amount >= 0 and approved_amount <= request_amount)'
];

for (const constraint of requiredConstraints) {
  assert(normalized.includes(constraint), `missing constraint: ${constraint}`);
}

assert(/constraint chk_service_orders_amounts check \([^)]*paid_amount \+ unpaid_amount = total_amount[^)]*\)/.test(normalized), 'missing service order amount invariant');

const moneyColumns = [
  'base_amount decimal(12,2)',
  'module_amount decimal(12,2)',
  'style_amount decimal(12,2)',
  'material_amount decimal(12,2)',
  'urgent_amount decimal(12,2)',
  'total_amount decimal(12,2)',
  'deposit_amount decimal(12,2)',
  'final_amount decimal(12,2)',
  'paid_amount decimal(12,2)',
  'unpaid_amount decimal(12,2)',
  'request_amount decimal(12,2)',
  'approved_amount decimal(12,2)'
];

for (const column of moneyColumns) {
  assert(normalized.includes(column), `money column should use DECIMAL(12,2): ${column}`);
}

assert(!/\bjson\b/i.test(schema), 'schema should not use JSON as primary business storage');
assert(normalized.includes('uploaded_by_name varchar(80)'), 'deliverable files should preserve uploaded_by_name');
assert(normalized.includes('handler_name varchar(80)'), 'after sales tickets should preserve handler_name');
assert(normalized.includes('created_by_name varchar(80)'), 'backup snapshots should preserve created_by_name');
for (const table of ['leads', 'quotes', 'service_orders', 'payments', 'refunds', 'deliverable_files', 'after_sales_tickets', 'student_accounts']) {
  assert(normalized.includes(`alter table ${table} add column version bigint not null default 0`), `missing business version column: ${table}`);
}
for (const model of mutableModels) {
  assert(model.source.includes('private long version'), `mutable model should expose version field: ${model.path}`);
  assert(model.source.includes('getVersion()'), `mutable model should expose version getter: ${model.path}`);
}
assert(seed.includes('ROLE-SUPER'), 'seed should include SUPER_ADMIN role');
assert(seed.includes('quote:write'), 'seed should include quote permissions');
assert(seed.includes('refund:write'), 'seed should include finance refund permission');
assert(storeInterface.includes('interface PlatformStore'), 'services should depend on PlatformStore abstraction');
assert(storeInterface.includes('inTransaction'), 'PlatformStore should expose transaction boundary');
assert(jdbcStore.includes('class JdbcPlatformStore implements PlatformStore'), 'JDBC store should implement PlatformStore');
assert(jdbcStore.includes('ConditionalOnProperty'), 'JDBC store should be gated by persistence-mode');
assert(!/fallback\./.test(jdbcStore), 'JDBC store should not delegate business persistence back to JsonStore');
assert(jdbcStore.includes('ThreadLocal<Connection> transactionConnection'), 'JDBC store should reuse one connection inside a transaction');
assert(jdbcStore.includes('setAutoCommit(false)'), 'JDBC transaction should disable autocommit');
assert(jdbcStore.includes('commit()'), 'JDBC transaction should commit successful work');
assert(jdbcStore.includes('rollbackQuietly'), 'JDBC transaction should rollback failed work');
assert((jdbcStore.match(/version = CASE WHEN NOT/g) || []).length >= 8, 'JDBC writes should advance versions only when mutable fields change');
assert(!/^\s*version = version \+ 1\s*$/m.test(jdbcStore), 'JDBC writes should not blindly advance every version on full-list writes');
assert(paymentService.includes('store.inTransaction'), 'payment callback should update payment and order in one store transaction');
assert(leadService.includes('store.inTransaction'), 'lead mutations should run inside a store transaction');
assert(orderService.includes('store.inTransaction'), 'order mutations should run inside a store transaction');
assert(operationsService.includes('store.inTransaction'), 'operations mutations should run inside a store transaction');
assert(jdbcStore.includes('replaceInternalWorkOrder'), 'JDBC store should persist lead internal work orders');
assert(migrationService.includes('JsonToMysqlMigrationService'), 'JSON to MySQL migration service should exist');
assert(migrationService.includes('writeAllFromJson'), 'migration service should copy every JsonStore dataset into the target store');
assert(migrationService.includes('idempotent-upsert'), 'migration service should expose idempotent import strategy');
assert(migrationService.includes('targetStore.inTransaction'), 'migration import should run in one target transaction');
assert(adminController.includes('/system/json-to-mysql'), 'admin controller should expose JSON to MySQL migration preview');
assert(adminController.includes('/system/json-to-mysql/import'), 'admin controller should expose JSON to MySQL import endpoint');
assert(appProperties.includes('persistenceMode'), 'AppProperties should expose persistence mode');

const migratedMethods = [
  'readAdminUsers',
  'writeAdminUsers',
  'readLeads',
  'writeLeads',
  'readQuotes',
  'writeQuotes',
  'readOrders',
  'writeOrders',
  'readPayments',
  'writePayments',
  'readRefunds',
  'writeRefunds',
  'readDeliverables',
  'writeDeliverables',
  'readTemplates',
  'writeTemplates',
  'readLogs',
  'writeLogs',
  'readNotifications',
  'writeNotifications',
  'readTickets',
  'writeTickets',
  'readContentBlocks',
  'writeContentBlocks',
  'readQuoteRules',
  'writeQuoteRules',
  'readStylePresets',
  'writeStylePresets',
  'readStudentAccounts',
  'readStudentAccountByTokenHash',
  'writeStudentAccounts',
  'readServicePackages',
  'writeServicePackages',
  'readSchoolRequirements',
  'writeSchoolRequirements',
  'readBackupSnapshots',
  'writeBackupSnapshots',
  'readTrafficEvents',
  'writeTrafficEvents'
];
for (const method of migratedMethods) {
  assert(hasPublicMethod(jdbcStore, method), `JDBC store should implement ${method}`);
  assert(!jdbcStore.includes(`${method}() { return fallback.`), `${method} should not fall back to JsonStore`);
}
assert(!/public\s+synchronized\s+[^\n]+read[A-Za-z0-9_]+\s*\(/.test(jdbcStore), 'JDBC read methods should not serialize callers with synchronized');

console.log(JSON.stringify({
  ok: true,
  tables: requiredTables.length,
  relations: requiredRelations.length,
  constraints: requiredConstraints.length,
  persistence: {
    interface: 'PlatformStore',
    mysqlStore: 'JdbcPlatformStore',
    migratedMethods
  },
  schemaPath,
  seedPath,
  actorNamesPath,
  backupCreatorPath,
  businessVersionsPath
}, null, 2));
