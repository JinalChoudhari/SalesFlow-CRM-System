package com.salesflow.controller;

import com.salesflow.dto.CustomerFilter;
import com.salesflow.dto.DealFilter;
import com.salesflow.dto.LeadFilter;
import com.salesflow.model.User;
import com.salesflow.security.CurrentUser;
import com.salesflow.service.CustomerService;
import com.salesflow.service.DealService;
import com.salesflow.service.LeadService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Global search across the leads, customers and deals the user is permitted to see. */
@Controller
@RequiredArgsConstructor
public class SearchController {
    private final CurrentUser currentUser;
    private final LeadService leads;
    private final CustomerService customers;
    private final DealService deals;

    @GetMapping("/search")
    public String search(@RequestParam(required = false) String q, Model model) {
        model.addAttribute("q", q);
        if (q != null && q.trim().length() >= 2) {
            User me = currentUser.get();
            var pr = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createdAt"));
            LeadFilter lf = new LeadFilter(); lf.setQ(q);
            CustomerFilter cf = new CustomerFilter(); cf.setQ(q);
            DealFilter df = new DealFilter(); df.setQ(q);
            model.addAttribute("leads", leads.search(me, lf, pr));
            model.addAttribute("customers", customers.search(me, cf, pr));
            model.addAttribute("deals", deals.search(me, df, pr));
            model.addAttribute("searched", true);
        }
        return "search/results";
    }
}
