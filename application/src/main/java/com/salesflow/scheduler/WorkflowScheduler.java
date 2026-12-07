package com.salesflow.scheduler;

import com.salesflow.service.CustomerService;
import com.salesflow.service.QuotationService;
import com.salesflow.service.WorkflowJobs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Runs workflow checks at a fixed interval (application timezone) and a nightly customer re-classification. */
@Component
public class WorkflowScheduler {
    private static final Logger log = LoggerFactory.getLogger(WorkflowScheduler.class);
    private final WorkflowJobs jobs;
    private final QuotationService quotations;
    private final CustomerService customers;

    public WorkflowScheduler(WorkflowJobs jobs, QuotationService quotations, CustomerService customers) {
        this.jobs = jobs; this.quotations = quotations; this.customers = customers;
    }

    @Scheduled(initialDelay = 30000, fixedDelayString = "${app.scheduler.fixed-delay-ms:60000}")
    public void run() {
        try { jobs.taskReminders(); } catch (Exception e) { log.error("Task reminder job failed", e); }
        try { jobs.overdueTasks(); } catch (Exception e) { log.error("Overdue task job failed", e); }
        try { jobs.inactiveDeals(); } catch (Exception e) { log.error("Inactive deal job failed", e); }
        try { quotations.expireDue(); } catch (Exception e) { log.error("Quotation expiry job failed", e); }
    }

    @Scheduled(cron = "0 0 2 * * *", zone = "${app.timezone:Asia/Kolkata}")
    public void nightly() {
        try { int n = customers.reclassifyAll(); log.info("Customer re-classification changed {} customers", n); }
        catch (Exception e) { log.error("Customer classification job failed", e); }
    }
}
