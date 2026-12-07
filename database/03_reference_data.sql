-- SalesFlow | 03 - REQUIRED reference data (roles, admin account, lookups, pipeline stages, settings)
-- Default admin login:  username "admin"  /  password "Password@123"   (change it after first login!)
USE salesflow;
SET NAMES utf8mb4;

INSERT INTO roles (id, role_name, description) VALUES
 (1, 'ADMIN',           'Configures and supervises the application'),
 (2, 'SALES_MANAGER',   'Manages the sales team, targets and forecasts'),
 (3, 'SALES_EXECUTIVE', 'Works assigned leads, customers, deals and quotations');

INSERT INTO users (id, full_name, email, username, password_hash, phone, role_id, manager_id, active, audit_access, created_at, updated_at)
VALUES (1, 'System Administrator', 'admin@salesflow.local', 'admin',
        '$2a$10$9GV4z7Zi6IWL3B2UPxuxh.7n4LZL9ekZhlHNTZiDZ6NH7iSqGYjtG', '+91 90000 00001', 1, NULL, 1, 1, NOW(), NOW());

INSERT INTO lead_sources (source_name) VALUES ('Website'),('Referral'),('Social Media'),('Campaign'),('Event'),('Manual Entry');

INSERT INTO lookup_values (category, label) VALUES
 ('INDUSTRY','IT & Software'),('INDUSTRY','Manufacturing'),('INDUSTRY','Healthcare'),('INDUSTRY','Education'),
 ('INDUSTRY','Retail'),('INDUSTRY','Finance'),('INDUSTRY','Logistics'),('INDUSTRY','Real Estate'),
 ('INDUSTRY','Hospitality'),('INDUSTRY','Other'),
 ('TASK_TYPE','Phone Call'),('TASK_TYPE','Email'),('TASK_TYPE','Meeting'),('TASK_TYPE','Product Demo'),
 ('TASK_TYPE','Site Visit'),('TASK_TYPE','General Follow-up'),
 ('LOSS_REASON','Price too high'),('LOSS_REASON','Chose a competitor'),('LOSS_REASON','No budget'),
 ('LOSS_REASON','No response'),('LOSS_REASON','Requirement changed'),('LOSS_REASON','Timing not right'),
 ('LOSS_REASON','Other');

INSERT INTO pipeline_stages (name, default_probability, position, stage_type) VALUES
 ('Qualification',10,1,'OPEN'),('Needs Analysis',25,2,'OPEN'),('Proposal / Quotation',50,3,'OPEN'),
 ('Negotiation',75,4,'OPEN'),('Won',100,5,'WON'),('Lost',0,6,'LOST');

INSERT INTO app_settings (setting_key, setting_value, updated_at) VALUES
 ('company.name','SalesFlow Demo Pvt. Ltd.',NOW()),
 ('company.address','5th Floor, Business Bay, Pimpri, Pune, Maharashtra 411018, India',NOW()),
 ('company.email','sales@salesflow.local',NOW()),
 ('company.phone','+91 20 5555 0100',NOW()),
 ('currency.symbol','₹',NOW()),
 ('quotation.validity_days','30',NOW()),
 ('quotation.default_terms','Prices are in INR and exclusive of taxes unless stated. Payment within 15 days of invoice. Delivery timelines are confirmed on order.',NOW()),
 ('reminder.intervals','1440,60',NOW()),
 ('reminder.overdue_manager_delay_hours','24',NOW()),
 ('deal.inactivity_days','14',NOW()),
 ('lead.transitions','NEW:CONTACTED,QUALIFIED,LOST,DISQUALIFIED;CONTACTED:QUALIFIED,PROPOSAL_NEGOTIATION,LOST,DISQUALIFIED;QUALIFIED:CONTACTED,PROPOSAL_NEGOTIATION,LOST,DISQUALIFIED;PROPOSAL_NEGOTIATION:QUALIFIED,LOST,DISQUALIFIED;LOST:NEW,CONTACTED;DISQUALIFIED:NEW;CONVERTED:',NOW()),
 ('customer.high_value_threshold','500000',NOW()),
 ('customer.regular_min_wins','3',NOW()),
 ('customer.new_days','30',NOW()),
 ('customer.inactive_days','90',NOW()),
 ('attachment.max_mb','10',NOW()),
 ('attachment.extensions','pdf,doc,docx,xls,xlsx,csv,txt,png,jpg,jpeg',NOW());
