package com.salesflow.service;

import com.salesflow.dto.ProductForm;
import com.salesflow.model.Product;
import com.salesflow.model.User;
import com.salesflow.repository.ProductRepository;
import com.salesflow.util.Normalizer;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProductService {
    private final ProductRepository products;
    private final AuditService audit;

    public Product get(Long id) { return products.findById(id).orElseThrow(() -> new NotFoundException("Product not found.")); }
    public List<Product> activeProducts() { return products.findByActiveTrueOrderByName(); }

    public Page<Product> search(String q, String category, String state, Pageable p) {
        Specification<Product> s = (r, qq, cb) -> cb.conjunction();
        if (q != null && !q.isBlank()) {
            String like = "%" + q.trim().toLowerCase() + "%";
            s = s.and((r, qq, cb) -> cb.or(cb.like(cb.lower(r.get("name")), like), cb.like(cb.lower(r.get("sku")), like)));
        }
        if (category != null && !category.isBlank()) s = s.and((r, qq, cb) -> cb.equal(r.get("category"), category));
        if ("ACTIVE".equals(state)) s = s.and((r, qq, cb) -> cb.isTrue(r.get("active")));
        if ("INACTIVE".equals(state)) s = s.and((r, qq, cb) -> cb.isFalse(r.get("active")));
        return products.findAll(s, p);
    }

    public List<String> categories() {
        return products.findAll().stream().map(Product::getCategory).filter(c -> c != null && !c.isBlank()).distinct().sorted().toList();
    }

    public ProductForm toForm(Product p) {
        ProductForm f = new ProductForm();
        f.setSku(p.getSku()); f.setName(p.getName()); f.setDescription(p.getDescription()); f.setCategory(p.getCategory());
        f.setUnitPrice(p.getUnitPrice()); f.setTaxRate(p.getTaxRate()); f.setUnitOfMeasure(p.getUnitOfMeasure()); f.setActive(p.isActive());
        return f;
    }

    @Transactional
    public Product save(User me, Long id, ProductForm f) {
        String sku = f.getSku().trim();
        Product p;
        if (id == null) {
            if (products.existsBySkuIgnoreCase(sku)) throw new BusinessException("A product with SKU " + sku + " already exists.");
            p = new Product();
            p.setCreatedAt(LocalDateTime.now());
        } else {
            p = get(id);
            products.findBySkuIgnoreCase(sku).ifPresent(o -> { if (!o.getId().equals(id)) throw new BusinessException("A product with SKU " + sku + " already exists."); });
        }
        p.setSku(sku);
        p.setName(Normalizer.text(f.getName()));
        p.setDescription(Normalizer.text(f.getDescription()));
        p.setCategory(Normalizer.text(f.getCategory()));
        p.setUnitPrice(f.getUnitPrice());
        p.setTaxRate(f.getTaxRate() == null ? java.math.BigDecimal.ZERO : f.getTaxRate());
        p.setUnitOfMeasure(Normalizer.text(f.getUnitOfMeasure()));
        p.setActive(f.isActive());
        p.setUpdatedAt(LocalDateTime.now());
        p = products.save(p);
        audit.log(me, id == null ? "PRODUCT_CREATE" : "PRODUCT_UPDATE", "PRODUCT", p.getId(), (id == null ? "Created product " : "Updated product ") + p.getSku());
        return p;
    }

    @Transactional
    public void toggle(User me, Long id) {
        Product p = get(id);
        p.setActive(!p.isActive());
        p.setUpdatedAt(LocalDateTime.now());
        products.save(p);
        audit.log(me, "PRODUCT_TOGGLE", "PRODUCT", id, (p.isActive() ? "Activated " : "Deactivated ") + p.getSku());
    }
}
