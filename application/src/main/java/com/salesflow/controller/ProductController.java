package com.salesflow.controller;

import com.salesflow.dto.ProductForm;
import com.salesflow.model.Product;
import com.salesflow.security.CurrentUser;
import com.salesflow.service.BusinessException;
import com.salesflow.service.ProductService;
import com.salesflow.util.Paging;
import com.salesflow.util.Web;
import jakarta.validation.Valid;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/products")
@RequiredArgsConstructor
public class ProductController {
    private static final Set<String> SORTS = Set.of("name", "sku", "unitPrice", "category", "createdAt");
    private final CurrentUser currentUser;
    private final ProductService products;

    @GetMapping
    public String list(@RequestParam(required = false) String q, @RequestParam(required = false) String category, @RequestParam(required = false) String state,
                       @RequestParam(defaultValue = "0") int page, @RequestParam(required = false) String sort, @RequestParam(required = false) String dir,
                       @RequestParam Map<String, String> all, Model model) {
        model.addAttribute("page", products.search(q, category, state, Paging.of(page, sort == null ? "name" : sort, sort == null ? "asc" : dir, SORTS, "name")));
        model.addAttribute("categories", products.categories());
        model.addAttribute("qs", Web.qs(all, "page"));
        model.addAttribute("q", q); model.addAttribute("category", category); model.addAttribute("state", state);
        model.addAttribute("sort", sort); model.addAttribute("dir", dir);
        return "products/list";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("form", new ProductForm());
        model.addAttribute("editing", false);
        model.addAttribute("categories", products.categories());
        return "products/form";
    }

    @PostMapping("/new")
    public String create(@Valid @ModelAttribute("form") ProductForm form, BindingResult br, Model model, RedirectAttributes ra) {
        model.addAttribute("editing", false);
        if (!br.hasErrors()) {
            try {
                products.save(currentUser.get(), null, form);
                ra.addFlashAttribute("success", "Product added.");
                return "redirect:/products";
            } catch (BusinessException e) { br.reject("business", e.getMessage()); }
        }
        model.addAttribute("categories", products.categories());
        return "products/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Product p = products.get(id);
        model.addAttribute("form", products.toForm(p));
        model.addAttribute("product", p);
        model.addAttribute("editing", true);
        model.addAttribute("categories", products.categories());
        return "products/form";
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") ProductForm form, BindingResult br, Model model, RedirectAttributes ra) {
        model.addAttribute("editing", true);
        model.addAttribute("product", products.get(id));
        if (!br.hasErrors()) {
            try {
                products.save(currentUser.get(), id, form);
                ra.addFlashAttribute("success", "Product updated.");
                return "redirect:/products";
            } catch (BusinessException e) { br.reject("business", e.getMessage()); }
        }
        model.addAttribute("categories", products.categories());
        return "products/form";
    }

    @PostMapping("/{id}/toggle")
    public String toggle(@PathVariable Long id, RedirectAttributes ra) {
        products.toggle(currentUser.get(), id);
        ra.addFlashAttribute("success", "Product status changed.");
        return "redirect:/products";
    }
}
