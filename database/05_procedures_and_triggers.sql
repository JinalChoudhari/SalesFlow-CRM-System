-- SalesFlow | 05 - optional stored procedures, triggers and maintenance helpers
-- The application does NOT depend on these; they are provided for DBAs and reporting.
USE salesflow;

DROP PROCEDURE IF EXISTS sp_weighted_forecast;
DROP PROCEDURE IF EXISTS sp_flag_inactive_deals;
DROP PROCEDURE IF EXISTS sp_expire_quotations;
DROP TRIGGER IF EXISTS trg_audit_no_update;
DROP TRIGGER IF EXISTS trg_audit_no_delete;

DELIMITER $$

-- Weighted forecast per stage for open deals closing in [p_from, p_to]
CREATE PROCEDURE sp_weighted_forecast(IN p_from DATE, IN p_to DATE)
BEGIN
  SELECT d.stage,
         COUNT(*)                                  AS deals,
         SUM(d.amount)                             AS open_pipeline,
         SUM(d.amount * d.probability / 100)       AS weighted_forecast
    FROM deals d
    JOIN pipeline_stages ps ON ps.name = d.stage
   WHERE ps.stage_type = 'OPEN'
     AND d.expected_close_date BETWEEN p_from AND p_to
   GROUP BY d.stage, ps.position
   ORDER BY ps.position;
END$$

-- Flag open deals with no activity for p_days days
CREATE PROCEDURE sp_flag_inactive_deals(IN p_days INT)
BEGIN
  UPDATE deals d
    JOIN pipeline_stages ps ON ps.name = d.stage
     SET d.inactive = 1
   WHERE ps.stage_type = 'OPEN'
     AND d.last_activity_at < (NOW() - INTERVAL p_days DAY);
  SELECT ROW_COUNT() AS flagged_deals;
END$$

-- Mark SENT quotations whose validity date has passed as EXPIRED
CREATE PROCEDURE sp_expire_quotations()
BEGIN
  UPDATE quotations SET status = 'EXPIRED', updated_at = NOW()
   WHERE status = 'SENT' AND valid_until < CURDATE();
  SELECT ROW_COUNT() AS expired_quotations;
END$$

-- Audit events are append-only: nobody (including the application account) can alter them.
CREATE TRIGGER trg_audit_no_update BEFORE UPDATE ON audit_logs
FOR EACH ROW
BEGIN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'audit_logs rows are immutable';
END$$

CREATE TRIGGER trg_audit_no_delete BEFORE DELETE ON audit_logs
FOR EACH ROW
BEGIN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'audit_logs rows cannot be deleted';
END$$

DELIMITER ;
