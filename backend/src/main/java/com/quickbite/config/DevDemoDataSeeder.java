package com.quickbite.config;

import com.quickbite.entity.ApprovalStatus;
import com.quickbite.entity.Category;
import com.quickbite.entity.Coupon;
import com.quickbite.entity.DiscountType;
import com.quickbite.entity.FoodItem;
import com.quickbite.entity.Restaurant;
import com.quickbite.entity.RestaurantServiceArea;
import com.quickbite.entity.Role;
import com.quickbite.entity.User;
import com.quickbite.repository.CategoryRepository;
import com.quickbite.repository.CouponRepository;
import com.quickbite.repository.FoodItemRepository;
import com.quickbite.repository.RestaurantRepository;
import com.quickbite.repository.RestaurantServiceAreaRepository;
import com.quickbite.repository.ReviewRepository;
import com.quickbite.repository.UserRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Optional, idempotent development-only demo data seeder.
 * Runs only under the "local" profile when quickbite.demo-seed.enabled=true.
 * Preserves all existing accounts and legacy restaurant ownership unchanged.
 */
@Component
@Profile("local")
@ConditionalOnProperty(prefix = "quickbite.demo-seed", name = "enabled", havingValue = "true")
@EnableConfigurationProperties(DevDemoSeedProperties.class)
public class DevDemoDataSeeder implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(DevDemoDataSeeder.class);

    private static final String OWNER_RESTAURANT_NAME = "Deccan Darbar Kitchen";

    private static final List<String> LEGACY_OR_BROKEN_IMAGES = List.of(
            "/images/food/biryani.jpg",
            "/images/food/pizza.jpg",
            "/images/food/curry-thali.jpg",
            "/images/food/tandoor-grill.jpg",
            "/images/food/snacks-dessert.jpg",
            "/images/food/malai-broccoli.jpg",
            "/images/food/garlic-bread.jpg"
    );

    private final DevDemoSeedProperties properties;
    private final UserRepository userRepository;
    private final RestaurantRepository restaurantRepository;
    private final CategoryRepository categoryRepository;
    private final FoodItemRepository foodItemRepository;
    private final RestaurantServiceAreaRepository serviceAreaRepository;
    private final CouponRepository couponRepository;
    private final ReviewRepository reviewRepository;
    private final PasswordEncoder passwordEncoder;

    public DevDemoDataSeeder(
            DevDemoSeedProperties properties,
            UserRepository userRepository,
            RestaurantRepository restaurantRepository,
            CategoryRepository categoryRepository,
            FoodItemRepository foodItemRepository,
            RestaurantServiceAreaRepository serviceAreaRepository,
            CouponRepository couponRepository,
            ReviewRepository reviewRepository,
            PasswordEncoder passwordEncoder) {

        this.properties = properties;
        this.userRepository = userRepository;
        this.restaurantRepository = restaurantRepository;
        this.categoryRepository = categoryRepository;
        this.foodItemRepository = foodItemRepository;
        this.serviceAreaRepository = serviceAreaRepository;
        this.couponRepository = couponRepository;
        this.reviewRepository = reviewRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        logger.info("Running optional local demo seed (preserving existing records)...");

        User demoCustomer = ensureDemoUser(
                properties.getCustomerEmail(),
                properties.getCustomerPassword(),
                "Aarav Sharma",
                "9822011001",
                "Flat 402, Deccan Heights, FC Road, Pune",
                "411004",
                Role.CUSTOMER
        );

        User demoOwner = ensureDemoUser(
                properties.getOwnerEmail(),
                properties.getOwnerPassword(),
                "Meera Kulkarni",
                "9822011002",
                "Shop 5, Bhandarkar Road, Deccan Gymkhana, Pune",
                "411004",
                Role.RESTAURANT_OWNER
        );

        User demoAdmin = ensureDemoUser(
                properties.getAdminEmail(),
                properties.getAdminPassword(),
                "Kabir Deshmukh",
                "9822011003",
                "QuickBite Hub, MG Road, Camp, Pune",
                "411001",
                Role.ADMIN
        );

        Map<String, Category> categories = ensureCategories();

        Restaurant ownerRestaurant = ensureOwnerRestaurant(demoOwner, demoAdmin);

        Map<String, Restaurant> restaurantsByName = new LinkedHashMap<>();
        for (Restaurant r : restaurantRepository.findAll()) {
            restaurantsByName.put(r.getName().trim().toLowerCase(Locale.ROOT), r);
        }
        if (ownerRestaurant != null) {
            restaurantsByName.put(OWNER_RESTAURANT_NAME.toLowerCase(Locale.ROOT), ownerRestaurant);
        }

        seedServiceAreas(restaurantsByName);
        int insertedItems = seedFoodItems(restaurantsByName, categories);
        seedCoupons();

        logger.info(
                "Local demo seed complete: categories={}, newFoodItems={}, demoCustomerPresent={}, demoOwnerPresent={}",
                categories.size(),
                insertedItems,
                demoCustomer != null,
                demoOwner != null
        );
    }

    private User ensureDemoUser(
            String rawEmail,
            String rawPassword,
            String fullName,
            String phone,
            String address,
            String pinCode,
            Role role) {

        if (rawEmail == null || rawEmail.isBlank()) {
            return null;
        }
        String email = rawEmail.trim().toLowerCase(Locale.ROOT);
        User existing = userRepository.findByEmail(email).orElse(null);
        if (existing != null) {
            return existing;
        }

        if (rawPassword == null || rawPassword.isBlank()) {
            logger.warn("Skipping demo user {} because local seed password is not configured", email);
            return null;
        }

        User user = new User(
                fullName,
                email,
                passwordEncoder.encode(rawPassword),
                phone,
                address,
                role
        );
        user.setPinCode(pinCode);
        user.setActive(true);
        return userRepository.saveAndFlush(user);
    }

    private Restaurant ensureOwnerRestaurant(User demoOwner, User demoAdmin) {
        if (demoOwner == null) {
            return null;
        }
        return restaurantRepository.findByOwner_Id(demoOwner.getId())
                .map(existing -> {
                    if (existing.getRating() != null
                            && existing.getRating().compareTo(new BigDecimal("4.60")) == 0
                            && reviewRepository.countByRestaurant_Id(existing.getId()) == 0) {
                        existing.setRating(BigDecimal.ZERO);
                        return restaurantRepository.saveAndFlush(existing);
                    }
                    return existing;
                })
                .orElseGet(() -> {
                    Restaurant restaurant = new Restaurant(
                            OWNER_RESTAURANT_NAME,
                            "Owner-managed Pune kitchen serving wholesome Maharashtrian thalis, biryanis, nashta, and fresh breads.",
                            "Indian",
                            "Shop 5, Bhandarkar Road, Deccan Gymkhana",
                            "Pune",
                            "9822011002"
                    );
                    restaurant.setOwner(demoOwner);
                    restaurant.setPinCode("411004");
                    restaurant.setApprovalStatus(ApprovalStatus.APPROVED);
                    restaurant.setReviewedBy(demoAdmin);
                    restaurant.setReviewedAt(LocalDateTime.now());
                    restaurant.setOpen(true);
                    restaurant.setActive(true);
                    restaurant.setRating(BigDecimal.ZERO);
                    restaurant.setDeliveryFee(new BigDecimal("25.00"));
                    return restaurantRepository.saveAndFlush(restaurant);
                });
    }

    private Map<String, Category> ensureCategories() {
        List<SeedCategory> defs = List.of(
                new SeedCategory("Breakfast & Nashta", "Kanda poha, rava upma, vada pav, medu vada, and fresh morning tiffin plates."),
                new SeedCategory("Biryani & Pulao", "Fragrant dum biryanis, basmati pulao, and festive rice bowls."),
                new SeedCategory("North Indian Curries", "Rich homestyle gravies, paneer curries, and slow-simmered dals."),
                new SeedCategory("South Indian & Dosa", "Crisp dosas, fluffy idlis, coastal curries, and coconut chutneys."),
                new SeedCategory("Pizzas & Pasta", "Stone-baked pizzas and creamy Italian pastas."),
                new SeedCategory("Sides", "Garlic breadsticks, masala fries, and crisp accompaniments."),
                new SeedCategory("Street Food & Chaat", "Tangy chaats, misal pav, pav bhaji, and crispy evening snacks."),
                new SeedCategory("Tandoor & Kebabs", "Charcoal-grilled tikkas, seekh kebabs, and smoky starters."),
                new SeedCategory("Breads & Rice", "Hand-rolled rotis, butter naan, bhakri, and steamed jeera rice."),
                new SeedCategory("Hot Beverages", "Traditional South Indian filter coffee, masala chai, and spiced teas."),
                new SeedCategory("Beverages & Lassi", "Chilled punjabi lassi, kokum sherbet, mint chaas, and cold coffee."),
                new SeedCategory("Desserts & Mithai", "Warm gulab jamun, shahi tukda, kulfi, and traditional sweets.")
        );

        Map<String, Category> result = new LinkedHashMap<>();
        for (SeedCategory def : defs) {
            Category cat = categoryRepository.findByNameIgnoreCase(def.name())
                    .orElseGet(() -> {
                        Category created = new Category(def.name(), def.description());
                        created.setActive(true);
                        return categoryRepository.saveAndFlush(created);
                    });
            result.put(def.name(), cat);
        }
        return result;
    }

    private void seedServiceAreas(Map<String, Restaurant> restaurantsByName) {
        addPinsIfRestaurantExists(restaurantsByName, "QuickBite Demo Spice Garden", List.of(
                new SeedPin("411001", "Camp"),
                new SeedPin("411004", "Deccan Gymkhana"),
                new SeedPin("411005", "Shivajinagar")
        ));
        addPinsIfRestaurantExists(restaurantsByName, "QuickBite Demo Royal Biryani House", List.of(
                new SeedPin("411001", "Camp"),
                new SeedPin("411004", "Deccan Gymkhana"),
                new SeedPin("411038", "Kothrud")
        ));
        addPinsIfRestaurantExists(restaurantsByName, OWNER_RESTAURANT_NAME, List.of(
                new SeedPin("411004", "Deccan Gymkhana"),
                new SeedPin("411001", "Camp"),
                new SeedPin("411005", "Shivajinagar"),
                new SeedPin("411038", "Kothrud")
        ));
        addPinsIfRestaurantExists(restaurantsByName, "QuickBite Demo Pizza Point", List.of(
                new SeedPin("400001", "Fort"),
                new SeedPin("400050", "Bandra West"),
                new SeedPin("400053", "Andheri West")
        ));
        addPinsIfRestaurantExists(restaurantsByName, "QuickBite Demo Coastal Kitchen", List.of(
                new SeedPin("560001", "MG Road"),
                new SeedPin("560034", "Koramangala"),
                new SeedPin("560038", "Indiranagar")
        ));
    }

    private void addPinsIfRestaurantExists(
            Map<String, Restaurant> restaurantsByName,
            String restaurantName,
            List<SeedPin> pins) {

        Restaurant restaurant = restaurantsByName.get(restaurantName.toLowerCase(Locale.ROOT));
        if (restaurant == null) {
            return;
        }
        for (SeedPin pin : pins) {
            if (serviceAreaRepository.findByRestaurant_IdAndPinCode(restaurant.getId(), pin.pinCode()).isEmpty()) {
                serviceAreaRepository.saveAndFlush(
                        new RestaurantServiceArea(restaurant, pin.pinCode(), pin.areaName()));
            }
        }
    }

    private int seedFoodItems(
            Map<String, Restaurant> restaurantsByName,
            Map<String, Category> categories) {

        int added = 0;

        // 1. QuickBite Demo Spice Garden (Pune, North Indian & Street Food) — 12 dishes
        added += seedMenuForRestaurant(restaurantsByName, categories, "QuickBite Demo Spice Garden", List.of(
                dish("North Indian Curries", "Paneer Butter Masala", "Cottage cheese cubes simmered in rich tomato-cashew butter gravy.", "240.00", true, true, "/images/food/paneer-butter-masala.jpg"),
                dish("North Indian Curries", "Dal Makhani", "Slow-cooked black lentils finished with cream and roasted cumin.", "195.00", true, true, "/images/food/dal-makhani.jpg"),
                dish("North Indian Curries", "Butter Chicken", "Char-grilled chicken tikka folded into velvety spiced makhani sauce.", "295.00", false, true, "/images/food/butter-chicken.jpg"),
                dish("Tandoor & Kebabs", "Paneer Tikka Platter", "Smoky marinated cottage cheese skewers served with mint chutney.", "220.00", true, true, "/images/food/paneer-tikka.jpg"),
                dish("Tandoor & Kebabs", "Tandoori Chicken Half", "Classic bone-in chicken marinated in yogurt and Kashmiri chilli.", "280.00", false, true, "/images/food/tandoori-chicken.jpg"),
                dish("Breads & Rice", "Garlic Butter Naan", "Fluffy clay-oven flatbread brushed with roasted garlic butter.", "65.00", true, true, "/images/food/garlic-naan.jpg"),
                dish("Breads & Rice", "Jeera Basmati Rice", "Fragrant long-grain basmati rice tempered with cumin and ghee.", "130.00", true, true, "/images/food/jeera-rice.jpg"),
                dish("Biryani & Pulao", "Green Peas Pulao", "Lightly spiced basmati pulao tossed with sweet green peas and whole spices.", "155.00", true, true, "/images/food/peas-pulao.jpg"),
                dish("Street Food & Chaat", "Punjabi Samosa Duo", "Crisp spiced potato-pea pastry served with tamarind chutney.", "70.00", true, true, "/images/food/samosa.jpg"),
                dish("Hot Beverages", "Adrak Elaichi Chai", "Brewed Assam milk tea infused with crushed ginger and green cardamom.", "40.00", true, true, "/images/food/ginger-tea.jpg"),
                dish("Beverages & Lassi", "Sweet Mango Lassi", "Chilled churned yogurt blended with Alphonso mango pulp.", "95.00", true, true, "/images/food/mango-lassi.jpg"),
                dish("Desserts & Mithai", "Saffron Rasmalai", "Soft cottage cheese dumplings soaked in cardamom-saffron milk.", "110.00", true, false, "/images/food/rasmalai.jpg")
        ));

        // 2. QuickBite Demo Pizza Point (Mumbai, Italian & Snacks) — 10 dishes
        added += seedMenuForRestaurant(restaurantsByName, categories, "QuickBite Demo Pizza Point", List.of(
                dish("Pizzas & Pasta", "Classic Margherita Pizza", "Hand-stretched crust topped with San Marzano sauce, mozzarella, and basil.", "229.00", true, true, "/images/food/margherita-pizza.jpg"),
                dish("Pizzas & Pasta", "Paneer Makhani Pizza", "Desi-Italian fusion pizza with spiced paneer tikka, onions, and peppers.", "299.00", true, true, "/images/food/paneer-makhani-pizza.jpg"),
                dish("Pizzas & Pasta", "Smoky Chicken Pepperoni Pizza", "Wood-fired thin crust loaded with herb-roasted chicken pepperoni.", "349.00", false, true, "/images/food/pepperoni-pizza.jpg"),
                dish("Pizzas & Pasta", "Creamy Alfredo Penne Pasta", "Penne tossed with garlic parmesan cream sauce and sweet corn.", "245.00", true, true, "/images/food/alfredo-pasta.jpg"),
                dish("Pizzas & Pasta", "Spicy Arrabbiata Chicken Pasta", "Tangy chilli-garlic tomato pasta with grilled herb chicken.", "275.00", false, true, "/images/food/arrabbiata-pasta.jpg"),
                dish("Sides", "Cheese Garlic Breadsticks", "Warm oven-baked garlic breadsticks served with creamy cheese dip.", "135.00", true, true, "/images/food/garlic-breadsticks.jpg"),
                dish("Sides", "Peri Peri Masala Fries", "Crispy potato fries dusted with house peri-peri spice blend.", "115.00", true, true, "/images/food/masala-fries.jpg"),
                dish("Beverages & Lassi", "Iced Mocha Cold Coffee", "Rich espresso shaken with chilled milk and dark cocoa.", "125.00", true, true, "/images/food/cold-coffee.jpg"),
                dish("Desserts & Mithai", "Warm Choco Lava Cake", "Molten dark chocolate centre cake dusted with sugar.", "109.00", true, true, "/images/food/choco-lava-cake.jpg"),
                dish("Pizzas & Pasta", "Truffle Mushroom Artisan Pizza", "Seasonal wild mushrooms, caramelised onions, and aged cheddar.", "389.00", true, false, "/images/food/mushroom-pizza.jpg")
        ));

        // 3. QuickBite Demo Coastal Kitchen (Bengaluru, South Indian & Coastal) — 11 dishes
        added += seedMenuForRestaurant(restaurantsByName, categories, "QuickBite Demo Coastal Kitchen", List.of(
                dish("South Indian & Dosa", "Ghee Masala Dosa", "Golden crisp crepe stuffed with spiced potato masala, sambar, and chutneys.", "120.00", true, true, "/images/food/masala-dosa.jpg"),
                dish("South Indian & Dosa", "Steamed Idli Vada Combo", "Three soft steamed rice cakes paired with crispy medu vada.", "95.00", true, true, "/images/food/idli-vada.jpg"),
                dish("Breakfast & Nashta", "Crispy Medu Vada Duo", "Two golden urad-dal lentil doughnuts crisp outside and airy inside.", "75.00", true, true, "/images/food/medu-vada.jpg"),
                dish("South Indian & Dosa", "Mangalorean Ghee Roast Chicken", "Fiery Kundapur spices slow-roasted with tender chicken and curry leaves.", "320.00", false, true, "/images/food/ghee-roast-chicken.jpg"),
                dish("South Indian & Dosa", "Malabar Fish Curry Bowl", "Tangy coconut-kokum coastal fish curry served with steamed matta rice.", "340.00", false, true, "/images/food/fish-curry.jpg"),
                dish("South Indian & Dosa", "Veg Kurma & Appam", "Three lacy coconut-fermented hoppers with aromatic mixed vegetable kurma.", "185.00", true, true, "/images/food/appam-stew.jpg"),
                dish("Breads & Rice", "Curd Rice Tempered", "Cooling yogurt rice finished with mustard seeds, ginger, and pomegranate.", "110.00", true, true, "/images/food/curd-rice.jpg"),
                dish("Street Food & Chaat", "Crispy Onion Pakoda", "Spiced gram-flour onion fritters served piping hot with tomato chutney.", "85.00", true, true, "/images/food/onion-pakoda.jpg"),
                dish("Beverages & Lassi", "Coastal Kokum Sherbet", "Refreshing tangy-sweet kokum drink chilled with roasted cumin.", "65.00", true, true, "/images/food/kokum-drink.jpg"),
                dish("Hot Beverages", "South Indian Filter Coffee", "Traditional stainless-steel decoction coffee frothed with milk.", "55.00", true, true, "/images/food/filter-coffee.jpg"),
                dish("South Indian & Dosa", "Neer Dosa Prawn Curry", "Delicate rice crepes paired with coastal prawn masala (weekend catch).", "390.00", false, false, "/images/food/prawn-curry.jpg")
        ));

        // 4. QuickBite Demo Royal Biryani House (Pune, Biryani & Kebabs) — 10 dishes
        added += seedMenuForRestaurant(restaurantsByName, categories, "QuickBite Demo Royal Biryani House", List.of(
                dish("Biryani & Pulao", "Hyderabadi Chicken Dum Biryani", "Slow-cooked saffron basmati rice layered with marinated chicken & mirchi ka salan.", "285.00", false, true, "/images/food/chicken-biryani.jpg"),
                dish("Biryani & Pulao", "Subz Paneer Dum Biryani", "Aromatic spiced paneer and seasonal vegetables cooked in sealed dum pot.", "235.00", true, true, "/images/food/veg-biryani.jpg"),
                dish("Biryani & Pulao", "Nizami Mutton Biryani", "Tender bone-in mutton sealed with aged basmati, mint, and browned onions.", "375.00", false, true, "/images/food/mutton-biryani.jpg"),
                dish("Biryani & Pulao", "Egg Dum Biryani", "Spiced boiled eggs layered with saffron rice and burhani raita.", "210.00", false, true, "/images/food/egg-biryani.jpg"),
                dish("Tandoor & Kebabs", "Chicken Seekh Kebab", "Juicy minced chicken skewers seasoned with ginger, coriander, and garam masala.", "250.00", false, true, "/images/food/seekh-kebab.jpg"),
                dish("Tandoor & Kebabs", "Hara Bhara Veg Kebab", "Pan-seared spinach, green pea, and cottage cheese medallions.", "175.00", true, true, "/images/food/hara-bhara-kebab.jpg"),
                dish("North Indian Curries", "Chicken Rogan Josh", "Slow-braised chicken in aromatic Kashmiri fennel and cardamom gravy.", "295.00", false, true, "/images/food/rogan-josh.jpg"),
                dish("Beverages & Lassi", "Mint Jeera Chaas", "Spiced buttermilk infused with fresh coriander and roasted cumin.", "50.00", true, true, "/images/food/chaas.jpg"),
                dish("Desserts & Mithai", "Shahi Tukda", "Crisp saffron-soaked bread pudding topped with rabri and pistachios.", "125.00", true, true, "/images/food/shahi-tukda.jpg"),
                dish("Biryani & Pulao", "Awadhi Jackfruit Biryani", "Chef seasonal tender jackfruit dum biryani with rosewater & saffron.", "265.00", true, false, "/images/food/jackfruit-biryani.jpg")
        ));

        // 5. Deccan Darbar Kitchen (Pune, Dedicated Approved Owner Kitchen) — 14 dishes
        added += seedMenuForRestaurant(restaurantsByName, categories, OWNER_RESTAURANT_NAME, List.of(
                dish("Breakfast & Nashta", "Maharashtrian Kanda Poha", "Light flattened-rice breakfast tempered with mustard seeds, curry leaves, peanuts, and onion.", "60.00", true, true, "/images/food/kanda-poha.jpg"),
                dish("Breakfast & Nashta", "Vegetable Rava Upma", "Savory roasted semolina cooked with green chillies, vegetables, and curry leaves.", "70.00", true, true, "/images/food/rava-upma.jpg"),
                dish("Breakfast & Nashta", "Mumbai Vada Pav", "Spiced batata vada tucked inside buttered ladi pav with dry garlic chutney.", "45.00", true, true, "/images/food/vada-pav.jpg"),
                dish("Hot Beverages", "Spiced Masala Chai", "Simmered Indian milk tea brewed with cardamom, cloves, cinnamon, and ginger.", "35.00", true, true, "/images/food/masala-chai.jpg"),
                dish("North Indian Curries", "Puneri Veg Special Thali", "Two sabzis, dal fry, two rotis, jeera rice, papad, pickle, and gulab jamun.", "230.00", true, true, "/images/food/veg-thali.jpg"),
                dish("North Indian Curries", "Kaju Paneer Masala", "Roasted cashews and paneer cubes in rich mildly spiced onion-tomato gravy.", "260.00", true, true, "/images/food/kaju-paneer.jpg"),
                dish("Biryani & Pulao", "Deccan Veg Tawa Pulao", "Mumbai-Pune street style spiced vegetable basmati rice with roasted papad.", "165.00", true, true, "/images/food/tawa-pulao.jpg"),
                dish("Biryani & Pulao", "Deccan Chicken Fry Biryani", "Spicy roasted chicken pieces layered over aromatic saffron biryani rice.", "295.00", false, true, "/images/food/chicken-biryani.jpg"),
                dish("Street Food & Chaat", "Puneri Misal Pav", "Sprouted moth-bean curry topped with crunchy farsan, onion, lemon, and two pavs.", "115.00", true, true, "/images/food/misal-pav.jpg"),
                dish("Street Food & Chaat", "Amul Butter Pav Bhaji", "Mashed spiced vegetable medley served with two toasted butter pavs.", "145.00", true, true, "/images/food/pav-bhaji.jpg"),
                dish("Tandoor & Kebabs", "Malai Broccoli Tandoor", "Creamy cardamom-marinated broccoli florets roasted crisp in tandoor.", "195.00", true, true, "/images/food/dish-placeholder.svg"),
                dish("Breads & Rice", "Jowar Bhakri Pair", "Two wholesome hand-patted sorghum flatbreads served with thecha.", "75.00", true, true, "/images/food/jowar-bhakri.jpg"),
                dish("Desserts & Mithai", "Hot Gulab Jamun (2 pcs)", "Soft khoya dumplings steeped in warm rose-cardamom sugar syrup.", "80.00", true, true, "/images/food/gulab-jamun.jpg"),
                dish("Desserts & Mithai", "Puran Poli with Ghee", "Traditional Maharashtrian sweet lentil flatbread (festive batch sold out).", "120.00", true, false, "/images/food/puran-poli.jpg")
        ));

        return added;
    }

    private void seedCoupons() {
        ensureCoupon(
                "WELCOME50",
                "Flat Rs. 50 off on orders above Rs. 199",
                DiscountType.FIXED,
                new BigDecimal("50.00"),
                new BigDecimal("199.00"),
                null,
                500
        );
        ensureCoupon(
                "QUICK20",
                "20% off up to Rs. 100 on orders above Rs. 249",
                DiscountType.PERCENTAGE,
                new BigDecimal("20.00"),
                new BigDecimal("249.00"),
                new BigDecimal("100.00"),
                500
        );
    }

    private void ensureCoupon(
            String code,
            String description,
            DiscountType type,
            BigDecimal value,
            BigDecimal minOrder,
            BigDecimal maxDiscount,
            int usageLimit) {

        if (couponRepository.existsByCodeIgnoreCase(code)) {
            return;
        }
        Coupon coupon = new Coupon();
        coupon.setCode(code);
        coupon.setDescription(description);
        coupon.setDiscountType(type);
        coupon.setDiscountValue(value);
        coupon.setMinOrderAmount(minOrder);
        coupon.setMaxDiscountAmount(maxDiscount);
        coupon.setValidFrom(LocalDateTime.now().minusDays(1));
        coupon.setValidUntil(LocalDateTime.now().plusDays(180));
        coupon.setUsageLimit(usageLimit);
        coupon.setActive(true);
        couponRepository.saveAndFlush(coupon);
    }

    private int seedMenuForRestaurant(
            Map<String, Restaurant> restaurantsByName,
            Map<String, Category> categories,
            String restaurantName,
            List<SeedDish> dishes) {

        Restaurant restaurant = restaurantsByName.get(restaurantName.toLowerCase(Locale.ROOT));
        if (restaurant == null) {
            return 0;
        }

        int inserted = 0;
        for (SeedDish dish : dishes) {
            FoodItem existing = foodItemRepository
                    .findByRestaurant_IdAndNameIgnoreCase(restaurant.getId(), dish.name())
                    .orElse(null);

            if (existing != null) {
                boolean changed = false;
                String currentImg = existing.getImageUrl();
                boolean needsImageFix = currentImg == null
                        || currentImg.isBlank()
                        || LEGACY_OR_BROKEN_IMAGES.contains(currentImg)
                        || ("Paneer Makhani Pizza".equalsIgnoreCase(dish.name())
                            && "/images/food/margherita-pizza.jpg".equals(currentImg));
                if (needsImageFix && !dish.imageUrl().equals(currentImg)) {
                    existing.setImageUrl(dish.imageUrl());
                    changed = true;
                }

                Category targetCategory = categories.get(dish.categoryName());
                if (targetCategory != null && isMisclassifiedDemoCategory(dish.name(), existing.getCategory().getName())) {
                    existing.setCategory(targetCategory);
                    changed = true;
                }

                if (changed) {
                    foodItemRepository.saveAndFlush(existing);
                }
                continue;
            }

            Category category = categories.get(dish.categoryName());
            if (category == null) {
                continue;
            }

            FoodItem item = new FoodItem(
                    restaurant,
                    category,
                    dish.name(),
                    dish.description(),
                    new BigDecimal(dish.price()),
                    dish.available(),
                    dish.vegetarian(),
                    dish.imageUrl()
            );
            foodItemRepository.saveAndFlush(item);
            inserted++;
        }
        return inserted;
    }

    private boolean isMisclassifiedDemoCategory(String dishName, String currentCategoryName) {
        if ("Veg Kurma & Appam".equalsIgnoreCase(dishName)
                && "North Indian Curries".equalsIgnoreCase(currentCategoryName)) {
            return true;
        }
        if (("Cheese Garlic Breadsticks".equalsIgnoreCase(dishName)
                || "Peri Peri Masala Fries".equalsIgnoreCase(dishName))
                && "Street Food & Chaat".equalsIgnoreCase(currentCategoryName)) {
            return true;
        }
        return "South Indian Filter Coffee".equalsIgnoreCase(dishName)
                && "Beverages & Lassi".equalsIgnoreCase(currentCategoryName);
    }

    private SeedDish dish(
            String categoryName,
            String name,
            String description,
            String price,
            boolean vegetarian,
            boolean available,
            String imageUrl) {
        return new SeedDish(categoryName, name, description, price, vegetarian, available, imageUrl);
    }

    private record SeedCategory(String name, String description) {
    }

    private record SeedPin(String pinCode, String areaName) {
    }

    private record SeedDish(
            String categoryName,
            String name,
            String description,
            String price,
            boolean vegetarian,
            boolean available,
            String imageUrl
    ) {
    }
}
