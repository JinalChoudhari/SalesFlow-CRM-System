package com.salesflow.repository;

/**
 * Native reporting / dashboard / forecast queries (NamedParameterJdbcTemplate).
 * Parameters: :ids (visible owner ids), :inclNull (1 = include unassigned leads), :from/:to (datetime, to exclusive),
 * :fromD/:toD (dates, inclusive), :now (datetime).
 */
public final class Sql {
    private Sql() {}

    private static final String LEAD_SCOPE = "(l.owner_id IN (:ids) OR (:inclNull = 1 AND l.owner_id IS NULL))";
    private static final String LEAD_RANGE = " AND l.created_at >= :from AND l.created_at < :to ";
    private static final String DEAL_STAGE = " JOIN pipeline_stages ps ON ps.name = d.stage ";
    private static final String WON_RANGE = " WHERE ps.stage_type = 'WON' AND d.owner_id IN (:ids) AND d.closed_at >= :from AND d.closed_at < :to ";

    // ---- leads
    public static final String LEADS_BY_STATUS = "SELECT l.status AS k, COUNT(*) AS n FROM leads l WHERE " + LEAD_SCOPE + LEAD_RANGE + "GROUP BY l.status ORDER BY n DESC";
    public static final String LEADS_BY_PRIORITY = "SELECT l.priority AS k, COUNT(*) AS n FROM leads l WHERE " + LEAD_SCOPE + LEAD_RANGE + "GROUP BY l.priority ORDER BY n DESC";
    public static final String LEADS_BY_SOURCE = "SELECT COALESCE(s.source_name, 'Unknown') AS k, COUNT(*) AS n, "
            + "SUM(CASE WHEN l.status = 'CONVERTED' THEN 1 ELSE 0 END) AS converted FROM leads l LEFT JOIN lead_sources s ON s.id = l.source_id "
            + "WHERE " + LEAD_SCOPE + LEAD_RANGE + "GROUP BY k ORDER BY n DESC";

    // ---- deals / pipeline
    public static final String DEALS_BY_STAGE = "SELECT d.stage AS k, ps.stage_type AS type, COUNT(*) AS n, COALESCE(SUM(d.amount), 0) AS amount, "
            + "COALESCE(SUM(d.amount * d.probability / 100), 0) AS weighted FROM deals d" + DEAL_STAGE
            + "WHERE d.owner_id IN (:ids) AND d.created_at >= :from AND d.created_at < :to GROUP BY d.stage, ps.stage_type, ps.position ORDER BY ps.position";
    public static final String PIPELINE_OPEN_BY_STAGE = "SELECT d.stage AS k, COUNT(*) AS n, COALESCE(SUM(d.amount), 0) AS amount, "
            + "COALESCE(SUM(d.amount * d.probability / 100), 0) AS weighted FROM deals d" + DEAL_STAGE
            + "WHERE ps.stage_type = 'OPEN' AND d.owner_id IN (:ids) GROUP BY d.stage, ps.position ORDER BY ps.position";
    public static final String WON_LOST = "SELECT ps.stage_type AS k, COUNT(*) AS n, COALESCE(SUM(CASE WHEN ps.stage_type = 'WON' THEN d.final_value ELSE d.amount END), 0) AS amount "
            + "FROM deals d" + DEAL_STAGE + "WHERE ps.stage_type IN ('WON', 'LOST') AND d.owner_id IN (:ids) AND d.closed_at >= :from AND d.closed_at < :to GROUP BY ps.stage_type";
    public static final String LOSS_REASONS = "SELECT COALESCE(d.outcome_reason, 'Not recorded') AS k, COUNT(*) AS n, COALESCE(SUM(d.amount), 0) AS amount FROM deals d" + DEAL_STAGE
            + "WHERE ps.stage_type = 'LOST' AND d.owner_id IN (:ids) AND d.closed_at >= :from AND d.closed_at < :to GROUP BY k ORDER BY n DESC";

    // ---- revenue (closed-won deals, by close date)
    public static final String REVENUE_TOTAL = "SELECT COALESCE(SUM(d.final_value), 0) AS total, COUNT(*) AS n FROM deals d" + DEAL_STAGE + WON_RANGE;
    public static final String REVENUE_BY_MONTH = "SELECT DATE_FORMAT(d.closed_at, '%Y-%m') AS k, COUNT(*) AS n, COALESCE(SUM(d.final_value), 0) AS revenue FROM deals d" + DEAL_STAGE + WON_RANGE
            + "GROUP BY DATE_FORMAT(d.closed_at, '%Y-%m') ORDER BY k";
    public static final String REVENUE_BY_OWNER = "SELECT u.full_name AS k, COUNT(*) AS n, COALESCE(SUM(d.final_value), 0) AS revenue FROM deals d" + DEAL_STAGE
            + "JOIN users u ON u.id = d.owner_id" + WON_RANGE + "GROUP BY u.id, u.full_name ORDER BY revenue DESC";
    public static final String REVENUE_BY_TEAM = "SELECT COALESCE(m.full_name, u.full_name) AS k, COUNT(*) AS n, COALESCE(SUM(d.final_value), 0) AS revenue FROM deals d" + DEAL_STAGE
            + "JOIN users u ON u.id = d.owner_id LEFT JOIN users m ON m.id = u.manager_id" + WON_RANGE + "GROUP BY COALESCE(m.full_name, u.full_name) ORDER BY revenue DESC";

    // ---- customers
    public static final String CUSTOMERS_BY_STATUS = "SELECT c.status AS k, COUNT(*) AS n FROM customers c WHERE c.owner_id IN (:ids) GROUP BY c.status ORDER BY n DESC";
    public static final String CUSTOMERS_BY_INDUSTRY = "SELECT COALESCE(c.industry, 'Unspecified') AS k, COUNT(*) AS n FROM customers c WHERE c.owner_id IN (:ids) GROUP BY k ORDER BY n DESC";
    public static final String CUSTOMERS_NEW_BY_MONTH = "SELECT DATE_FORMAT(c.created_at, '%Y-%m') AS k, COUNT(*) AS n FROM customers c WHERE c.owner_id IN (:ids) AND c.created_at >= :from AND c.created_at < :to GROUP BY DATE_FORMAT(c.created_at, '%Y-%m') ORDER BY k";

    // ---- activities
    public static final String TASKS_BY_STATUS = "SELECT t.status AS k, COUNT(*) AS n FROM tasks t WHERE t.assigned_to_id IN (:ids) AND t.due_at >= :from AND t.due_at < :to GROUP BY t.status ORDER BY n DESC";
    public static final String TASKS_BY_TYPE = "SELECT t.activity_type AS k, COUNT(*) AS n FROM tasks t WHERE t.assigned_to_id IN (:ids) AND t.due_at >= :from AND t.due_at < :to GROUP BY t.activity_type ORDER BY n DESC";
    public static final String TASKS_OVERDUE_BY_USER = "SELECT u.full_name AS k, COUNT(*) AS n FROM tasks t JOIN users u ON u.id = t.assigned_to_id "
            + "WHERE t.assigned_to_id IN (:ids) AND t.status IN ('PENDING', 'IN_PROGRESS') AND t.due_at < :now GROUP BY u.id, u.full_name ORDER BY n DESC";

    // ---- quotations (visible when created by, or customer owned by, a visible user)
    private static final String Q_SCOPE = " FROM quotations q JOIN customers c ON c.id = q.customer_id WHERE (q.created_by_id IN (:ids) OR c.owner_id IN (:ids)) AND q.issue_date >= :fromD AND q.issue_date <= :toD ";
    public static final String QUOTATIONS_BY_STATUS = "SELECT q.status AS k, COUNT(*) AS n, COALESCE(SUM(q.grand_total), 0) AS amount" + Q_SCOPE + "GROUP BY q.status ORDER BY n DESC";
    public static final String QUOTATIONS_BY_MONTH = "SELECT DATE_FORMAT(q.issue_date, '%Y-%m') AS k, COUNT(*) AS n, COALESCE(SUM(q.grand_total), 0) AS amount" + Q_SCOPE + "GROUP BY DATE_FORMAT(q.issue_date, '%Y-%m') ORDER BY k";

    // ---- team performance
    public static final String EXEC_PERFORMANCE = "SELECT u.id AS id, u.full_name AS name, "
            + "(SELECT COUNT(*) FROM leads l WHERE l.owner_id = u.id AND l.created_at >= :from AND l.created_at < :to) AS leads, "
            + "(SELECT COUNT(*) FROM leads l WHERE l.owner_id = u.id AND l.status <> 'NEW' AND l.created_at >= :from AND l.created_at < :to) AS contacted, "
            + "(SELECT COUNT(*) FROM leads l WHERE l.owner_id = u.id AND l.status = 'CONVERTED' AND l.created_at >= :from AND l.created_at < :to) AS converted, "
            + "(SELECT COUNT(*) FROM leads l WHERE l.owner_id = u.id AND l.status IN ('NEW', 'CONTACTED', 'QUALIFIED', 'PROPOSAL_NEGOTIATION')) AS open_leads, "
            + "(SELECT COUNT(*) FROM deals d JOIN pipeline_stages ps ON ps.name = d.stage WHERE d.owner_id = u.id AND ps.stage_type = 'WON' AND d.closed_at >= :from AND d.closed_at < :to) AS won, "
            + "(SELECT COALESCE(SUM(d.final_value), 0) FROM deals d JOIN pipeline_stages ps ON ps.name = d.stage WHERE d.owner_id = u.id AND ps.stage_type = 'WON' AND d.closed_at >= :from AND d.closed_at < :to) AS revenue, "
            + "(SELECT COUNT(*) FROM deals d JOIN pipeline_stages ps ON ps.name = d.stage WHERE d.owner_id = u.id AND ps.stage_type = 'OPEN') AS open_deals, "
            + "(SELECT COALESCE(SUM(d.amount), 0) FROM deals d JOIN pipeline_stages ps ON ps.name = d.stage WHERE d.owner_id = u.id AND ps.stage_type = 'OPEN') AS open_value, "
            + "(SELECT COUNT(*) FROM tasks t WHERE t.assigned_to_id = u.id AND t.status IN ('PENDING', 'IN_PROGRESS')) AS pending_tasks, "
            + "(SELECT COUNT(*) FROM tasks t WHERE t.assigned_to_id = u.id AND t.status IN ('PENDING', 'IN_PROGRESS') AND t.due_at < :now) AS overdue_tasks "
            + "FROM users u JOIN roles r ON r.id = u.role_id WHERE u.id IN (:ids) AND u.active = 1 AND r.role_name <> 'ADMIN' ORDER BY revenue DESC, name";

    // ---- forecast (open deals with an expected close date in [:fromD, :toD])
    private static final String FC_WHERE = " WHERE ps.stage_type = 'OPEN' AND d.owner_id IN (:ids) AND d.expected_close_date >= :fromD AND d.expected_close_date <= :toD ";
    private static final String FC_SUMS = "COUNT(*) AS n, COALESCE(SUM(d.amount), 0) AS amount, COALESCE(SUM(d.amount * d.probability / 100), 0) AS weighted ";
    public static final String FC_BY_STAGE = "SELECT d.stage AS k, " + FC_SUMS + "FROM deals d" + DEAL_STAGE + FC_WHERE + "GROUP BY d.stage, ps.position ORDER BY ps.position";
    public static final String FC_BY_OWNER = "SELECT u.full_name AS k, " + FC_SUMS + "FROM deals d" + DEAL_STAGE + "JOIN users u ON u.id = d.owner_id" + FC_WHERE + "GROUP BY u.id, u.full_name ORDER BY weighted DESC";
    public static final String FC_BY_TEAM = "SELECT COALESCE(m.full_name, u.full_name) AS k, " + FC_SUMS + "FROM deals d" + DEAL_STAGE
            + "JOIN users u ON u.id = d.owner_id LEFT JOIN users m ON m.id = u.manager_id" + FC_WHERE + "GROUP BY COALESCE(m.full_name, u.full_name) ORDER BY weighted DESC";
    public static final String FC_BY_MONTH = "SELECT DATE_FORMAT(d.expected_close_date, '%Y-%m') AS k, " + FC_SUMS + "FROM deals d" + DEAL_STAGE + FC_WHERE
            + "GROUP BY DATE_FORMAT(d.expected_close_date, '%Y-%m') ORDER BY k";
    public static final String FC_UNDATED = "SELECT COUNT(*) AS n, COALESCE(SUM(d.amount), 0) AS amount FROM deals d" + DEAL_STAGE
            + "WHERE ps.stage_type = 'OPEN' AND d.owner_id IN (:ids) AND d.expected_close_date IS NULL";
    public static final String FC_PAST_DUE = "SELECT COUNT(*) AS n, COALESCE(SUM(d.amount), 0) AS amount FROM deals d" + DEAL_STAGE
            + "WHERE ps.stage_type = 'OPEN' AND d.owner_id IN (:ids) AND d.expected_close_date < :fromD";
}
