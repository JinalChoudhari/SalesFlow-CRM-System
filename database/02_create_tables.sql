-- SalesFlow | 02 - tables, relationships, constraints and indexes
USE salesflow;
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS duplicate_reviews, audit_logs, workflow_events, sales_targets, attachments,
  quotation_items, quotations, products, notifications, communications, tasks, assignment_history,
  stage_history, deals, pipeline_stages, leads, customers, lookup_values, lead_sources,
  app_settings, number_sequences, users, roles;

SET FOREIGN_KEY_CHECKS = 1;

CREATE TABLE roles (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  role_name   VARCHAR(30)  NOT NULL,
  description VARCHAR(200),
  CONSTRAINT uq_roles_name UNIQUE (role_name)
) ENGINE=InnoDB;

CREATE TABLE users (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  full_name     VARCHAR(100) NOT NULL,
  email         VARCHAR(150) NOT NULL,
  username      VARCHAR(50)  NOT NULL,
  password_hash VARCHAR(100) NOT NULL,
  phone         VARCHAR(30),
  role_id       BIGINT       NOT NULL,
  manager_id    BIGINT,
  active        TINYINT(1)   NOT NULL DEFAULT 1,
  audit_access  TINYINT(1)   NOT NULL DEFAULT 0,
  created_at    DATETIME     NOT NULL,
  updated_at    DATETIME     NOT NULL,
  CONSTRAINT uq_users_email    UNIQUE (email),
  CONSTRAINT uq_users_username UNIQUE (username),
  CONSTRAINT fk_users_role     FOREIGN KEY (role_id)    REFERENCES roles (id),
  CONSTRAINT fk_users_manager  FOREIGN KEY (manager_id) REFERENCES users (id) ON DELETE SET NULL,
  INDEX idx_users_role (role_id),
  INDEX idx_users_manager (manager_id)
) ENGINE=InnoDB;

CREATE TABLE lead_sources (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  source_name VARCHAR(60) NOT NULL,
  active      TINYINT(1)  NOT NULL DEFAULT 1,
  CONSTRAINT uq_lead_sources_name UNIQUE (source_name)
) ENGINE=InnoDB;

CREATE TABLE lookup_values (
  id       BIGINT AUTO_INCREMENT PRIMARY KEY,
  category VARCHAR(30)  NOT NULL,   -- INDUSTRY, TASK_TYPE, LOSS_REASON
  label    VARCHAR(100) NOT NULL,
  active   TINYINT(1)   NOT NULL DEFAULT 1,
  CONSTRAINT uq_lookup UNIQUE (category, label)
) ENGINE=InnoDB;

CREATE TABLE customers (
  id               BIGINT AUTO_INCREMENT PRIMARY KEY,
  customer_name    VARCHAR(120) NOT NULL,
  company          VARCHAR(150),
  email            VARCHAR(150),
  email_normalized VARCHAR(150),
  phone            VARCHAR(30),
  phone_normalized VARCHAR(20),
  industry         VARCHAR(100),
  address          VARCHAR(300),
  status           VARCHAR(20)  NOT NULL DEFAULT 'NEW',
  owner_id         BIGINT,
  created_by_id    BIGINT,
  notes            TEXT,
  preferences      TEXT,
  requirements     TEXT,
  created_at       DATETIME NOT NULL,
  updated_at       DATETIME NOT NULL,
  CONSTRAINT fk_customers_owner   FOREIGN KEY (owner_id)      REFERENCES users (id) ON DELETE SET NULL,
  CONSTRAINT fk_customers_creator FOREIGN KEY (created_by_id) REFERENCES users (id) ON DELETE SET NULL,
  CONSTRAINT ck_customers_status CHECK (status IN ('NEW','ACTIVE','REGULAR','HIGH_VALUE','INACTIVE')),
  INDEX idx_customers_owner (owner_id),
  INDEX idx_customers_status (status),
  INDEX idx_customers_email (email_normalized),
  INDEX idx_customers_phone (phone_normalized),
  INDEX idx_customers_company (company)
) ENGINE=InnoDB;

CREATE TABLE leads (
  id                    BIGINT AUTO_INCREMENT PRIMARY KEY,
  lead_name             VARCHAR(120) NOT NULL,
  company               VARCHAR(150),
  email                 VARCHAR(150),
  email_normalized      VARCHAR(150),
  phone                 VARCHAR(30),
  phone_normalized      VARCHAR(20),
  source_id             BIGINT,
  industry              VARCHAR(100),
  location              VARCHAR(150),
  requirement           TEXT,
  budget                DECIMAL(15,2),
  priority              VARCHAR(10)  NOT NULL DEFAULT 'MEDIUM',
  status                VARCHAR(30)  NOT NULL DEFAULT 'NEW',
  owner_id              BIGINT,
  assigned_by_id        BIGINT,
  created_by_id         BIGINT,
  notes                 TEXT,
  converted_customer_id BIGINT,
  converted_at          DATETIME,
  created_at            DATETIME NOT NULL,
  updated_at            DATETIME NOT NULL,
  CONSTRAINT fk_leads_source    FOREIGN KEY (source_id)             REFERENCES lead_sources (id) ON DELETE SET NULL,
  CONSTRAINT fk_leads_owner     FOREIGN KEY (owner_id)              REFERENCES users (id) ON DELETE SET NULL,
  CONSTRAINT fk_leads_assigner  FOREIGN KEY (assigned_by_id)        REFERENCES users (id) ON DELETE SET NULL,
  CONSTRAINT fk_leads_creator   FOREIGN KEY (created_by_id)         REFERENCES users (id) ON DELETE SET NULL,
  CONSTRAINT fk_leads_customer  FOREIGN KEY (converted_customer_id) REFERENCES customers (id) ON DELETE SET NULL,
  CONSTRAINT ck_leads_priority CHECK (priority IN ('HIGH','MEDIUM','LOW')),
  CONSTRAINT ck_leads_status CHECK (status IN ('NEW','CONTACTED','QUALIFIED','PROPOSAL_NEGOTIATION','CONVERTED','LOST','DISQUALIFIED')),
  INDEX idx_leads_owner (owner_id),
  INDEX idx_leads_status (status),
  INDEX idx_leads_priority (priority),
  INDEX idx_leads_source (source_id),
  INDEX idx_leads_created (created_at),
  INDEX idx_leads_email (email_normalized),
  INDEX idx_leads_phone (phone_normalized),
  INDEX idx_leads_company (company)
) ENGINE=InnoDB;

CREATE TABLE pipeline_stages (
  id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
  name                VARCHAR(50) NOT NULL,
  default_probability INT         NOT NULL,
  position            INT         NOT NULL,
  stage_type          VARCHAR(10) NOT NULL DEFAULT 'OPEN',   -- OPEN, WON, LOST
  active              TINYINT(1)  NOT NULL DEFAULT 1,
  CONSTRAINT uq_stage_name UNIQUE (name),
  CONSTRAINT ck_stage_prob CHECK (default_probability BETWEEN 0 AND 100),
  CONSTRAINT ck_stage_type CHECK (stage_type IN ('OPEN','WON','LOST'))
) ENGINE=InnoDB;

CREATE TABLE deals (
  id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
  title               VARCHAR(150)  NOT NULL,
  customer_id         BIGINT        NOT NULL,
  lead_id             BIGINT,
  owner_id            BIGINT        NOT NULL,
  amount              DECIMAL(15,2) NOT NULL DEFAULT 0,
  probability         INT           NOT NULL DEFAULT 0,
  stage               VARCHAR(50)   NOT NULL,
  expected_close_date DATE,
  source              VARCHAR(60),
  notes               TEXT,
  outcome_reason      VARCHAR(255),
  final_value         DECIMAL(15,2),
  closed_at           DATETIME,
  last_activity_at    DATETIME      NOT NULL,
  inactive            TINYINT(1)    NOT NULL DEFAULT 0,
  created_by_id       BIGINT,
  created_at          DATETIME      NOT NULL,
  updated_at          DATETIME      NOT NULL,
  CONSTRAINT fk_deals_customer FOREIGN KEY (customer_id)   REFERENCES customers (id),
  CONSTRAINT fk_deals_lead     FOREIGN KEY (lead_id)       REFERENCES leads (id) ON DELETE SET NULL,
  CONSTRAINT fk_deals_owner    FOREIGN KEY (owner_id)      REFERENCES users (id),
  CONSTRAINT fk_deals_creator  FOREIGN KEY (created_by_id) REFERENCES users (id) ON DELETE SET NULL,
  CONSTRAINT fk_deals_stage    FOREIGN KEY (stage)         REFERENCES pipeline_stages (name) ON UPDATE CASCADE,
  CONSTRAINT ck_deals_prob   CHECK (probability BETWEEN 0 AND 100),
  CONSTRAINT ck_deals_amount CHECK (amount >= 0),
  INDEX idx_deals_owner (owner_id),
  INDEX idx_deals_customer (customer_id),
  INDEX idx_deals_stage (stage),
  INDEX idx_deals_close (expected_close_date),
  INDEX idx_deals_activity (last_activity_at)
) ENGINE=InnoDB;

CREATE TABLE stage_history (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  deal_id       BIGINT      NOT NULL,
  from_stage    VARCHAR(50),
  to_stage      VARCHAR(50) NOT NULL,
  changed_by_id BIGINT,
  changed_at    DATETIME    NOT NULL,
  CONSTRAINT fk_sh_deal FOREIGN KEY (deal_id)       REFERENCES deals (id) ON DELETE CASCADE,
  CONSTRAINT fk_sh_user FOREIGN KEY (changed_by_id) REFERENCES users (id) ON DELETE SET NULL,
  INDEX idx_sh_deal (deal_id)
) ENGINE=InnoDB;

CREATE TABLE assignment_history (
  id             BIGINT AUTO_INCREMENT PRIMARY KEY,
  entity_type    VARCHAR(20) NOT NULL,
  entity_id      BIGINT      NOT NULL,
  from_user_id   BIGINT,
  to_user_id     BIGINT      NOT NULL,
  assigned_by_id BIGINT,
  assigned_at    DATETIME    NOT NULL,
  CONSTRAINT fk_ah_from FOREIGN KEY (from_user_id)   REFERENCES users (id) ON DELETE SET NULL,
  CONSTRAINT fk_ah_to   FOREIGN KEY (to_user_id)     REFERENCES users (id),
  CONSTRAINT fk_ah_by   FOREIGN KEY (assigned_by_id) REFERENCES users (id) ON DELETE SET NULL,
  INDEX idx_ah_entity (entity_type, entity_id)
) ENGINE=InnoDB;

CREATE TABLE tasks (
  id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
  title               VARCHAR(200) NOT NULL,
  activity_type       VARCHAR(40)  NOT NULL,
  related_entity_type VARCHAR(20),
  related_entity_id   BIGINT,
  assigned_to_id      BIGINT       NOT NULL,
  created_by_id       BIGINT,
  due_at              DATETIME     NOT NULL,
  priority            VARCHAR(10)  NOT NULL DEFAULT 'MEDIUM',
  status              VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
  description         TEXT,
  outcome             TEXT,
  completed_at        DATETIME,
  created_at          DATETIME NOT NULL,
  updated_at          DATETIME NOT NULL,
  CONSTRAINT fk_tasks_assignee FOREIGN KEY (assigned_to_id) REFERENCES users (id),
  CONSTRAINT fk_tasks_creator  FOREIGN KEY (created_by_id)  REFERENCES users (id) ON DELETE SET NULL,
  CONSTRAINT ck_tasks_status   CHECK (status IN ('PENDING','IN_PROGRESS','COMPLETED','CANCELLED')),
  CONSTRAINT ck_tasks_priority CHECK (priority IN ('HIGH','MEDIUM','LOW')),
  INDEX idx_tasks_assignee (assigned_to_id),
  INDEX idx_tasks_due (due_at),
  INDEX idx_tasks_status (status),
  INDEX idx_tasks_entity (related_entity_type, related_entity_id)
) ENGINE=InnoDB;

CREATE TABLE communications (
  id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
  related_entity_type VARCHAR(20) NOT NULL,
  related_entity_id   BIGINT      NOT NULL,
  communication_type  VARCHAR(20) NOT NULL,   -- CALL, EMAIL, MEETING, DEMO, NOTE, SYSTEM
  subject             VARCHAR(200),
  notes               TEXT,
  created_by_id       BIGINT,
  created_at          DATETIME NOT NULL,
  CONSTRAINT fk_comm_user FOREIGN KEY (created_by_id) REFERENCES users (id) ON DELETE SET NULL,
  INDEX idx_comm_entity (related_entity_type, related_entity_id, created_at),
  INDEX idx_comm_user (created_by_id)
) ENGINE=InnoDB;

CREATE TABLE notifications (
  id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id             BIGINT       NOT NULL,
  title               VARCHAR(200) NOT NULL,
  message             VARCHAR(500),
  related_entity_type VARCHAR(20),
  related_entity_id   BIGINT,
  is_read             TINYINT(1)   NOT NULL DEFAULT 0,
  dedup_key           VARCHAR(190),
  created_at          DATETIME     NOT NULL,
  CONSTRAINT fk_notif_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT uq_notif_dedup UNIQUE (user_id, dedup_key),
  INDEX idx_notif_user (user_id, is_read, created_at)
) ENGINE=InnoDB;

CREATE TABLE products (
  id              BIGINT AUTO_INCREMENT PRIMARY KEY,
  sku             VARCHAR(40)   NOT NULL,
  name            VARCHAR(150)  NOT NULL,
  description     TEXT,
  category        VARCHAR(80),
  unit_price      DECIMAL(15,2) NOT NULL,
  tax_rate        DECIMAL(5,2)  NOT NULL DEFAULT 0,
  unit_of_measure VARCHAR(30),
  active          TINYINT(1)    NOT NULL DEFAULT 1,
  created_at      DATETIME NOT NULL,
  updated_at      DATETIME NOT NULL,
  CONSTRAINT uq_products_sku UNIQUE (sku),
  CONSTRAINT ck_products_price CHECK (unit_price >= 0),
  CONSTRAINT ck_products_tax CHECK (tax_rate BETWEEN 0 AND 100),
  INDEX idx_products_category (category),
  INDEX idx_products_active (active)
) ENGINE=InnoDB;

CREATE TABLE quotations (
  id               BIGINT AUTO_INCREMENT PRIMARY KEY,
  quotation_number VARCHAR(30) NOT NULL,
  version          INT         NOT NULL DEFAULT 1,
  customer_id      BIGINT      NOT NULL,
  deal_id          BIGINT,
  created_by_id    BIGINT      NOT NULL,
  issue_date       DATE        NOT NULL,
  valid_until      DATE        NOT NULL,
  status           VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
  subtotal         DECIMAL(15,2) NOT NULL DEFAULT 0,
  discount_total   DECIMAL(15,2) NOT NULL DEFAULT 0,
  tax_total        DECIMAL(15,2) NOT NULL DEFAULT 0,
  grand_total      DECIMAL(15,2) NOT NULL DEFAULT 0,
  terms            TEXT,
  notes            TEXT,
  billing_details  VARCHAR(500),
  contact_details  VARCHAR(300),
  parent_id        BIGINT,
  sent_at          DATETIME,
  created_at       DATETIME NOT NULL,
  updated_at       DATETIME NOT NULL,
  CONSTRAINT uq_quotation_number UNIQUE (quotation_number, version),
  CONSTRAINT fk_quot_customer FOREIGN KEY (customer_id)   REFERENCES customers (id),
  CONSTRAINT fk_quot_deal     FOREIGN KEY (deal_id)       REFERENCES deals (id) ON DELETE SET NULL,
  CONSTRAINT fk_quot_creator  FOREIGN KEY (created_by_id) REFERENCES users (id),
  CONSTRAINT fk_quot_parent   FOREIGN KEY (parent_id)     REFERENCES quotations (id) ON DELETE SET NULL,
  CONSTRAINT ck_quot_status CHECK (status IN ('DRAFT','SENT','ACCEPTED','REJECTED','EXPIRED')),
  INDEX idx_quot_customer (customer_id),
  INDEX idx_quot_deal (deal_id),
  INDEX idx_quot_status (status),
  INDEX idx_quot_creator (created_by_id)
) ENGINE=InnoDB;

CREATE TABLE quotation_items (
  id                   BIGINT AUTO_INCREMENT PRIMARY KEY,
  quotation_id         BIGINT        NOT NULL,
  product_id           BIGINT,
  sku_snapshot         VARCHAR(40),
  name_snapshot        VARCHAR(150)  NOT NULL,
  description_snapshot VARCHAR(500),
  quantity             DECIMAL(12,2) NOT NULL,
  unit_price_snapshot  DECIMAL(15,2) NOT NULL,
  discount_percent     DECIMAL(5,2)  NOT NULL DEFAULT 0,
  tax_rate             DECIMAL(5,2)  NOT NULL DEFAULT 0,
  line_total           DECIMAL(15,2) NOT NULL,
  line_position        INT           NOT NULL DEFAULT 0,
  CONSTRAINT fk_qi_quotation FOREIGN KEY (quotation_id) REFERENCES quotations (id) ON DELETE CASCADE,
  CONSTRAINT fk_qi_product   FOREIGN KEY (product_id)   REFERENCES products (id) ON DELETE SET NULL,
  CONSTRAINT ck_qi_qty CHECK (quantity > 0),
  CONSTRAINT ck_qi_discount CHECK (discount_percent BETWEEN 0 AND 100),
  INDEX idx_qi_quotation (quotation_id)
) ENGINE=InnoDB;

CREATE TABLE attachments (
  id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
  original_name       VARCHAR(255) NOT NULL,
  storage_name        VARCHAR(100) NOT NULL,
  storage_path        VARCHAR(500) NOT NULL,
  content_type        VARCHAR(100),
  file_size           BIGINT       NOT NULL,
  uploaded_by_id      BIGINT,
  related_entity_type VARCHAR(20)  NOT NULL,
  related_entity_id   BIGINT       NOT NULL,
  created_at          DATETIME     NOT NULL,
  CONSTRAINT uq_attach_storage UNIQUE (storage_name),
  CONSTRAINT fk_attach_user FOREIGN KEY (uploaded_by_id) REFERENCES users (id) ON DELETE SET NULL,
  INDEX idx_attach_entity (related_entity_type, related_entity_id)
) ENGINE=InnoDB;

CREATE TABLE sales_targets (
  id              BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id         BIGINT,
  team_manager_id BIGINT,
  period_type     VARCHAR(10)   NOT NULL,   -- MONTHLY, QUARTERLY
  period_start    DATE          NOT NULL,
  period_end      DATE          NOT NULL,
  target_amount   DECIMAL(15,2) NOT NULL,
  created_by_id   BIGINT,
  created_at      DATETIME      NOT NULL,
  CONSTRAINT fk_st_user    FOREIGN KEY (user_id)         REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_st_team    FOREIGN KEY (team_manager_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_st_creator FOREIGN KEY (created_by_id)   REFERENCES users (id) ON DELETE SET NULL,
  CONSTRAINT ck_st_owner  CHECK (user_id IS NOT NULL OR team_manager_id IS NOT NULL),
  CONSTRAINT ck_st_period CHECK (period_end >= period_start),
  CONSTRAINT ck_st_amount CHECK (target_amount > 0),
  INDEX idx_st_period (period_start, period_end)
) ENGINE=InnoDB;

CREATE TABLE workflow_events (
  id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
  event_type          VARCHAR(50)  NOT NULL,
  related_entity_type VARCHAR(20),
  related_entity_id   BIGINT,
  event_time          DATETIME     NOT NULL,
  processing_status   VARCHAR(20)  NOT NULL,
  deduplication_key   VARCHAR(190) NOT NULL,
  details             VARCHAR(500),
  CONSTRAINT uq_wf_dedup UNIQUE (deduplication_key),
  INDEX idx_wf_type (event_type, event_time)
) ENGINE=InnoDB;

CREATE TABLE audit_logs (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  actor_id    BIGINT,
  action      VARCHAR(40)  NOT NULL,
  entity_type VARCHAR(30),
  entity_id   BIGINT,
  summary     VARCHAR(500) NOT NULL,
  details     TEXT,
  created_at  DATETIME     NOT NULL,
  CONSTRAINT fk_audit_actor FOREIGN KEY (actor_id) REFERENCES users (id) ON DELETE SET NULL,
  INDEX idx_audit_actor (actor_id),
  INDEX idx_audit_entity (entity_type, entity_id),
  INDEX idx_audit_created (created_at)
) ENGINE=InnoDB;

CREATE TABLE duplicate_reviews (
  id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
  entity_type         VARCHAR(20)  NOT NULL,
  candidate_record_id BIGINT,
  matched_type        VARCHAR(20),
  matched_record_id   BIGINT       NOT NULL,
  match_reason        VARCHAR(200) NOT NULL,
  review_status       VARCHAR(20)  NOT NULL,   -- OVERRIDDEN, SKIPPED, OPENED
  reason_note         VARCHAR(300),
  reviewed_by_id      BIGINT,
  created_at          DATETIME     NOT NULL,
  CONSTRAINT fk_dr_user FOREIGN KEY (reviewed_by_id) REFERENCES users (id) ON DELETE SET NULL,
  INDEX idx_dr_status (review_status)
) ENGINE=InnoDB;

CREATE TABLE app_settings (
  setting_key   VARCHAR(80)   NOT NULL PRIMARY KEY,
  setting_value VARCHAR(2000),
  updated_at    DATETIME
) ENGINE=InnoDB;

CREATE TABLE number_sequences (
  seq_name VARCHAR(50) NOT NULL PRIMARY KEY,
  next_val BIGINT      NOT NULL
) ENGINE=InnoDB;
