package com.glowbeauty.backend.config;

import com.glowbeauty.backend.entity.Category;
import com.glowbeauty.backend.entity.Coupon;
import com.glowbeauty.backend.entity.Product;
import com.glowbeauty.backend.entity.StoreSetting;
import com.glowbeauty.backend.entity.User;
import com.glowbeauty.backend.repository.CategoryRepository;
import com.glowbeauty.backend.repository.CouponRepository;
import com.glowbeauty.backend.repository.ProductRepository;
import com.glowbeauty.backend.repository.StoreSettingRepository;
import com.glowbeauty.backend.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Seeds the 7 beauty categories, beauty products, coupons, store settings,
 * and administrator account (when ADMIN_EMAIL and ADMIN_PASSWORD are provided).
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final CouponRepository couponRepository;
    private final StoreSettingRepository settingRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.email:}")
    private String adminEmail;

    @Value("${app.admin.password:}")
    private String adminPassword;

    @Value("${app.admin.name:Glow Beauty Administrator}")
    private String adminName;

    @Value("${app.admin.phone:9000000000}")
    private String adminPhone;

    public DataInitializer(
        CategoryRepository categoryRepository,
        ProductRepository productRepository,
        CouponRepository couponRepository,
        StoreSettingRepository settingRepository,
        UserRepository userRepository,
        PasswordEncoder passwordEncoder
    ) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.couponRepository = couponRepository;
        this.settingRepository = settingRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        seedCategories();
        seedProducts();
        seedCoupons();
        seedSettings();
        seedAdminAccount();
    }

    private void seedCategories() {
        if (categoryRepository.count() > 0) {
            return;
        }
        categoryRepository.saveAll(List.of(
            new Category("makeup", "Makeup", "💄", "Lipsticks, foundations, eyeshadows & mascaras", true, 1),
            new Category("skincare", "Skincare", "🧴", "Hydrating serums, gel creams & broad-spectrum SPF", true, 2),
            new Category("haircare", "Haircare", "✨", "Nourishing oils, serums & scalp treatments", true, 3),
            new Category("fragrances", "Fragrances", "🌸", "Signature perfumes & floral mists", true, 4),
            new Category("bath-and-body", "Bath & Body", "🛁", "Whipped body butters, washes & scrubs", true, 5),
            new Category("beauty-tools", "Beauty Tools", "🪞", "Makeup brushes, jade rollers & gua sha tools", true, 6),
            new Category("personal-care", "Personal Care", "🌿", "Daily hygiene, lip balms & hand care essentials", true, 7)
        ));
    }

    private void seedProducts() {
        if (productRepository.count() > 0) {
            return;
        }

        List<Product> initialProducts = List.of(
            new Product(
                "prod-1",
                "Velvet Matte Liquid Lipstick - Berry Rose",
                "M.A.C Cosmetics",
                "makeup",
                1850,
                2200,
                "16% OFF",
                4.8,
                1420,
                "Bestseller",
                "https://images.unsplash.com/photo-1586495777744-4413f21062fa?auto=format&fit=crop&w=600&q=80",
                "Long-lasting, smudge-proof velvet liquid lipstick infused with hydrating vitamin E.",
                45
            ),
            new Product(
                "prod-2",
                "Fit Me Matte + Poreless Liquid Foundation",
                "Maybelline New York",
                "makeup",
                549,
                699,
                "21% OFF",
                4.6,
                3890,
                "Trending",
                "https://images.unsplash.com/photo-1522335789203-aabd1fc54bc9?auto=format&fit=crop&w=600&q=80",
                "Lightweight, breathable liquid formula that refines pores and leaves a natural matte finish.",
                80
            ),
            new Product(
                "prod-3",
                "Rose Gold Sunset 18-Shade Eyeshadow Palette",
                "Huda Beauty",
                "makeup",
                4350,
                5375,
                "19% OFF",
                4.9,
                860,
                "Recommended",
                "https://images.unsplash.com/photo-1512496015851-a90fb38ba796?auto=format&fit=crop&w=600&q=80",
                "Highly pigmented duo-chromes, buttery mattes and dazzling glitters for day-to-night looks.",
                30
            ),
            new Product(
                "prod-4",
                "Hyaluronic Acid 2% + B5 Hydration Serum",
                "The Ordinary",
                "skincare",
                700,
                850,
                "18% OFF",
                4.7,
                5210,
                "Bestseller",
                "https://images.unsplash.com/photo-1620916566398-39f1143ab7be?auto=format&fit=crop&w=600&q=80",
                "Water-based formulation combining low, medium, and high molecular-weight hyaluronic acid molecules.",
                100
            ),
            new Product(
                "prod-5",
                "Eau De Parfum - Bloom Petals 50ml",
                "Gucci",
                "fragrances",
                6850,
                7900,
                "13% OFF",
                4.9,
                412,
                "Recommended",
                "https://images.unsplash.com/photo-1592945403244-b3fbafd7f539?auto=format&fit=crop&w=600&q=80",
                "An intoxicating blend of tuberose, jasmine bud extract, and Rangoon Creeper for a floral signature.",
                20
            ),
            new Product(
                "prod-6",
                "Glow & Dew Multi-Action Cheek & Lip Tint",
                "Glow Botanicals",
                "makeup",
                699,
                999,
                "30% OFF",
                4.5,
                978,
                "New Arrival",
                "https://images.unsplash.com/photo-1596462502278-27bfdc403348?auto=format&fit=crop&w=600&q=80",
                "Creamy, blendable multi-pot tint enriched with beetroot extract and jojoba seed oil.",
                65
            ),
            new Product(
                "prod-7",
                "Radiant Rose Hip Seed Cold-Pressed Face Oil",
                "Kama Ayurveda",
                "skincare",
                1950,
                2400,
                "19% OFF",
                4.8,
                654,
                "Trending",
                "https://images.unsplash.com/photo-1608248597359-71c19b0d1935?auto=format&fit=crop&w=600&q=80",
                "Pure, virgin organic seed oil that hydrates, revitalizes tone, and smooths fine texture.",
                40
            ),
            new Product(
                "prod-8",
                "Voluminous Lash Paradise Waterproof Mascara",
                "L'Oréal Paris",
                "makeup",
                799,
                999,
                "20% OFF",
                4.6,
                2840,
                "Bestseller",
                "https://images.unsplash.com/photo-1591360236480-4ed861025fa1?auto=format&fit=crop&w=600&q=80",
                "Feathery soft full lash fringe with intense black pigment that stays up to 36 hours.",
                75
            ),
            new Product(
                "prod-9",
                "Ceramide & Vitamin C Brightening Gel Cream",
                "Laneige",
                "skincare",
                1850,
                2150,
                "14% OFF",
                4.7,
                1120,
                "Recommended",
                "https://images.unsplash.com/photo-1556228720-195a672e8a03?auto=format&fit=crop&w=600&q=80",
                "Ultra-hydrating gel cream formulated with micro-hyaluronic acid and brightening vitamin C.",
                55
            ),
            new Product(
                "prod-10",
                "On-the-Go Nude Mini Lipstick Trio",
                "Nykaa Cosmetics",
                "makeup",
                899,
                1299,
                "31% OFF",
                4.6,
                3100,
                "Trending",
                "https://images.unsplash.com/photo-1571781926291-c477ebfd024b?auto=format&fit=crop&w=600&q=80",
                "Trio of universal nude shades in rich satin-matte finish, travel-friendly packaging.",
                90
            ),
            new Product(
                "prod-11",
                "Rosemary & Biotin Hair Strengthening Oil",
                "Forest Essentials",
                "haircare",
                1450,
                1750,
                "17% OFF",
                4.9,
                1980,
                "Bestseller",
                "https://images.unsplash.com/photo-1535585209827-a15fcdbc4c2d?auto=format&fit=crop&w=600&q=80",
                "Herbal scalp stimulating infusion powered by rosemary leaf extract, bhringraj, and biotin.",
                60
            ),
            new Product(
                "prod-12",
                "Dewy Ultra-Light Sunscreen Gel SPF 50+ PA++++",
                "Dot & Key",
                "skincare",
                495,
                595,
                "17% OFF",
                4.7,
                4720,
                "Trending",
                "https://images.unsplash.com/photo-1598440947619-2c35fc9aa908?auto=format&fit=crop&w=600&q=80",
                "Zero white-cast, water-light broad spectrum sunscreen gel infused with cica and hyaluronic acid.",
                110
            ),
            new Product(
                "prod-13",
                "Whipped Shea & Rosewater Body Butter",
                "The Body Shop",
                "bath-and-body",
                1195,
                1495,
                "20% OFF",
                4.8,
                920,
                "New Arrival",
                "https://images.unsplash.com/photo-1608248543803-ba4f8c70ae0b?auto=format&fit=crop&w=600&q=80",
                "96-hour moisture-rich whipped body butter infused with community-fair-trade shea butter and rose extract.",
                70
            ),
            new Product(
                "prod-14",
                "Rose Quartz Gua Sha & Pro Makeup Brush Set",
                "Glow Studio Tools",
                "beauty-tools",
                1299,
                1699,
                "24% OFF",
                4.8,
                530,
                "New Arrival",
                "https://images.unsplash.com/photo-1596462502278-27bfdc403348?auto=format&fit=crop&w=600&q=80",
                "Sculpting natural rose quartz facial roller & ultra-soft vegan synthetic blending brush kit.",
                50
            ),
            new Product(
                "prod-15",
                "Peptide & Honey Overnight Lip & Hand Repair Duo",
                "Plum Goodness",
                "personal-care",
                599,
                799,
                "25% OFF",
                4.7,
                640,
                "New Arrival",
                "https://images.unsplash.com/photo-1556228720-195a672e8a03?auto=format&fit=crop&w=600&q=80",
                "Nourishing daily personal care kit with shea hand cream and restorative peptide lip treatment.",
                85
            )
        );

        productRepository.saveAll(initialProducts);
    }

    private void seedCoupons() {
        if (couponRepository.count() > 0) {
            return;
        }
        couponRepository.saveAll(List.of(
            new Coupon("GLOW20", 20, 499, 500, true, LocalDate.now().plusYears(1)),
            new Coupon("BEAUTY10", 10, 299, 300, true, LocalDate.now().plusYears(1))
        ));
    }

    private void seedSettings() {
        if (!settingRepository.existsById("storeName")) {
            settingRepository.save(new StoreSetting("storeName", "Glow Beauty Store"));
        }
        if (!settingRepository.existsById("announcementText")) {
            settingRepository.save(new StoreSetting(
                "announcementText",
                "GRAND GLOW SALE: Flat 20% OFF orders over ₹499 with code GLOW20 | Free Delivery over ₹499"
            ));
        }
    }

    private void seedAdminAccount() {
        if (adminEmail == null || adminEmail.isBlank() || adminPassword == null || adminPassword.isBlank()) {
            log.warn("ADMIN_EMAIL or ADMIN_PASSWORD is not configured; skipping administrator account initialization.");
            return;
        }
        String normalizedEmail = adminEmail.trim().toLowerCase();
        String trimmedPassword = adminPassword.trim();
        User admin = userRepository.findByEmailIgnoreCase(normalizedEmail).orElseGet(User::new);
        admin.setFullName(adminName.trim());
        admin.setEmail(normalizedEmail);
        String digits = adminPhone.replaceAll("\\D", "");
        if (digits.length() > 10) digits = digits.substring(digits.length() - 10);
        admin.setPhone("+91" + (digits.length() == 10 ? digits : "9000000000"));
        admin.setPasswordHash(passwordEncoder.encode(trimmedPassword));
        admin.setRole("ADMIN");
        admin.setEmailVerified(true);
        admin.setActive(true);
        if (admin.getVerifiedAt() == null) {
            admin.setVerifiedAt(Instant.now());
        }
        userRepository.save(admin);
        log.info("Administrator account initialized for {}", normalizedEmail);
    }
}
