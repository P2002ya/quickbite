package com.quickbite.config;

import com.quickbite.entity.ApprovalStatus;
import com.quickbite.entity.Category;
import com.quickbite.entity.FoodItem;
import com.quickbite.entity.Restaurant;
import com.quickbite.entity.RestaurantServiceArea;
import com.quickbite.entity.Role;
import com.quickbite.entity.User;
import com.quickbite.repository.CategoryRepository;
import com.quickbite.repository.FoodItemRepository;
import com.quickbite.repository.RestaurantRepository;
import com.quickbite.repository.RestaurantServiceAreaRepository;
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

    private static final String IMG_BIRYANI = "/images/food/biryani.jpg";
    private static final String IMG_PIZZA = "/images/food/pizza.jpg";
    private static final String IMG_CURRY = "/images/food/curry-thali.jpg";
    private static final String IMG_TANDOOR = "/images/food/tandoor-grill.jpg";
    private static final String IMG_SNACKS = "/images/food/snacks-dessert.jpg";

    private final DevDemoSeedProperties properties;
    private final UserRepository userRepository;
    private final RestaurantRepository restaurantRepository;
    private final CategoryRepository categoryRepository;
    private final FoodItemRepository foodItemRepository;
    private final RestaurantServiceAreaRepository serviceAreaRepository;
    private final PasswordEncoder passwordEncoder;

    public DevDemoDataSeeder(
            DevDemoSeedProperties properties,
            UserRepository userRepository,
            RestaurantRepository restaurantRepository,
            CategoryRepository categoryRepository,
            FoodItemRepository foodItemRepository,
            RestaurantServiceAreaRepository serviceAreaRepository,
            PasswordEncoder passwordEncoder) {

        this.properties = properties;
        this.userRepository = userRepository;
        this.restaurantRepository = restaurantRepository;
        this.categoryRepository = categoryRepository;
        this.foodItemRepository = foodItemRepository;
        this.serviceAreaRepository = serviceAreaRepository;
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
                .orElseGet(() -> {
                    Restaurant restaurant = new Restaurant(
                            OWNER_RESTAURANT_NAME,
                            "Owner-managed Pune kitchen serving wholesome Maharashtrian thalis, biryanis, and fresh breads.",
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
                    restaurant.setRating(new BigDecimal("4.60"));
                    restaurant.setDeliveryFee(new BigDecimal("25.00"));
                    return restaurantRepository.saveAndFlush(restaurant);
                });
    }

    private Map<String, Category> ensureCategories() {
        List<SeedCategory> defs = List.of(
                new SeedCategory("Biryani & Pulao", "Fragrant dum biryanis, basmati pulao, and festive rice bowls."),
                new SeedCategory("North Indian Curries", "Rich homestyle gravies, paneer curries, and slow-simmered dals."),
                new SeedCategory("South Indian & Dosa", "Crisp dosas, fluffy idlis, coastal curries, and coconut chutneys."),
                new SeedCategory("Pizzas & Pasta", "Stone-baked pizzas, garlic breads, and creamy Italian pastas."),
                new SeedCategory("Street Food & Chaat", "Tangy chaats, vada pav, pav bhaji, and crispy evening snacks."),
                new SeedCategory("Tandoor & Kebabs", "Charcoal-grilled tikkas, seekh kebabs, and smoky starters."),
                new SeedCategory("Breads & Rice", "Hand-rolled rotis, butter naan, bhakri, and steamed jeera rice."),
                new SeedCategory("Beverages & Lassi", "Chilled punjabi lassi, kokum sherbet, masala chai, and cold coffee."),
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

        // 1. QuickBite Demo Spice Garden (Pune, North Indian & Street Food) — 10 dishes
        added += seedMenuForRestaurant(restaurantsByName, categories, "QuickBite Demo Spice Garden", List.of(
                dish("North Indian Curries", "Paneer Butter Masala", "Cottage cheese cubes simmered in rich tomato-cashew butter gravy.", "240.00", true, true, IMG_CURRY),
                dish("North Indian Curries", "Dal Makhani", "Slow-cooked black lentils finished with cream and roasted cumin.", "195.00", true, true, IMG_CURRY),
                dish("North Indian Curries", "Butter Chicken", "Char-grilled chicken tikka folded into velvety spiced makhani sauce.", "295.00", false, true, IMG_CURRY),
                dish("Tandoor & Kebabs", "Paneer Tikka Platter", "Smoky marinated cottage cheese skewers served with mint chutney.", "220.00", true, true, IMG_TANDOOR),
                dish("Tandoor & Kebabs", "Tandoori Chicken Half", "Classic bone-in chicken marinated in yogurt and Kashmiri chilli.", "280.00", false, true, IMG_TANDOOR),
                dish("Breads & Rice", "Garlic Butter Naan", "Fluffy clay-oven flatbread brushed with roasted garlic butter.", "65.00", true, true, IMG_CURRY),
                dish("Breads & Rice", "Jeera Basmati Rice", "Fragrant long-grain basmati rice tempered with cumin and ghee.", "130.00", true, true, IMG_BIRYANI),
                dish("Street Food & Chaat", "Punjabi Samosa Duo", "Crisp spiced potato-pea pastry served with tamarind chutney.", "70.00", true, true, IMG_SNACKS),
                dish("Beverages & Lassi", "Sweet Mango Lassi", "Chilled churned yogurt blended with Alphonso mango pulp.", "95.00", true, true, IMG_SNACKS),
                dish("Desserts & Mithai", "Saffron Rasmalai", "Soft cottage cheese dumplings soaked in cardamom-saffron milk.", "110.00", true, false, IMG_SNACKS)
        ));

        // 2. QuickBite Demo Pizza Point (Mumbai, Italian & Snacks) — 10 dishes
        added += seedMenuForRestaurant(restaurantsByName, categories, "QuickBite Demo Pizza Point", List.of(
                dish("Pizzas & Pasta", "Classic Margherita Pizza", "Hand-stretched crust topped with San Marzano sauce, mozzarella, and basil.", "229.00", true, true, IMG_PIZZA),
                dish("Pizzas & Pasta", "Paneer Makhani Pizza", "Desi-Italian fusion pizza with spiced paneer tikka, onions, and peppers.", "299.00", true, true, IMG_PIZZA),
                dish("Pizzas & Pasta", "Smoky Chicken Pepperoni Pizza", "Wood-fired thin crust loaded with herb-roasted chicken pepperoni.", "349.00", false, true, IMG_PIZZA),
                dish("Pizzas & Pasta", "Creamy Alfredo Penne Pasta", "Penne tossed with garlic parmesan cream sauce and sweet corn.", "245.00", true, true, IMG_PIZZA),
                dish("Pizzas & Pasta", "Spicy Arrabbiata Chicken Pasta", "Tangy chilli-garlic tomato pasta with grilled herb chicken.", "275.00", false, true, IMG_PIZZA),
                dish("Street Food & Chaat", "Cheese Garlic Breadsticks", "Warm oven-baked garlic loaf topped with melted mozzarella.", "135.00", true, true, IMG_SNACKS),
                dish("Street Food & Chaat", "Peri Peri Masala Fries", "Crispy potato fries dusted with house peri-peri spice blend.", "115.00", true, true, IMG_SNACKS),
                dish("Beverages & Lassi", "Iced Mocha Cold Coffee", "Rich espresso shaken with chilled milk and dark cocoa.", "125.00", true, true, IMG_SNACKS),
                dish("Desserts & Mithai", "Warm Choco Lava Cake", "Molten dark chocolate centre cake dusted with sugar.", "109.00", true, true, IMG_SNACKS),
                dish("Pizzas & Pasta", "Truffle Mushroom Artisan Pizza", "Seasonal wild mushrooms, caramelised onions, and aged cheddar.", "389.00", true, false, IMG_PIZZA)
        ));

        // 3. QuickBite Demo Coastal Kitchen (Bengaluru, South Indian & Coastal) — 10 dishes
        added += seedMenuForRestaurant(restaurantsByName, categories, "QuickBite Demo Coastal Kitchen", List.of(
                dish("South Indian & Dosa", "Ghee Masala Dosa", "Golden crisp crepe stuffed with spiced potato masala, sambar, and chutneys.", "120.00", true, true, IMG_CURRY),
                dish("South Indian & Dosa", "Steamed Idli Vada Combo", "Three soft steamed rice cakes paired with crispy medu vada.", "95.00", true, true, IMG_SNACKS),
                dish("South Indian & Dosa", "Mangalorean Ghee Roast Chicken", "Fiery Kundapur spices slow-roasted with tender chicken and curry leaves.", "320.00", false, true, IMG_TANDOOR),
                dish("South Indian & Dosa", "Malabar Fish Curry Bowl", "Tangy coconut-kokum coastal fish curry served with steamed matta rice.", "340.00", false, true, IMG_CURRY),
                dish("North Indian Curries", "Veg Kurma & Appam", "Three lacy coconut-fermented hoppers with aromatic mixed vegetable kurma.", "185.00", true, true, IMG_CURRY),
                dish("Breads & Rice", "Curd Rice Tempered", "Cooling yogurt rice finished with mustard seeds, ginger, and pomegranate.", "110.00", true, true, IMG_BIRYANI),
                dish("Street Food & Chaat", "Crispy Onion Pakoda", "Spiced gram-flour fritters served piping hot with coconut chutney.", "85.00", true, true, IMG_SNACKS),
                dish("Beverages & Lassi", "Coastal Kokum Sherbet", "Refreshing tangy-sweet kokum drink chilled with roasted cumin.", "65.00", true, true, IMG_SNACKS),
                dish("Beverages & Lassi", "South Indian Filter Coffee", "Traditional brass-tumbler decoction coffee frothed with milk.", "55.00", true, true, IMG_SNACKS),
                dish("South Indian & Dosa", "Neer Dosa Prawn Curry", "Delicate rice crepes paired with coastal prawn masala (weekend catch).", "390.00", false, false, IMG_CURRY)
        ));

        // 4. QuickBite Demo Royal Biryani House (Pune, Biryani & Kebabs) — 10 dishes
        added += seedMenuForRestaurant(restaurantsByName, categories, "QuickBite Demo Royal Biryani House", List.of(
                dish("Biryani & Pulao", "Hyderabadi Chicken Dum Biryani", "Slow-cooked saffron basmati rice layered with marinated chicken & mirchi ka salan.", "285.00", false, true, IMG_BIRYANI),
                dish("Biryani & Pulao", "Subz Paneer Dum Biryani", "Aromatic spiced paneer and seasonal vegetables cooked in sealed dum pot.", "235.00", true, true, IMG_BIRYANI),
                dish("Biryani & Pulao", "Nizami Mutton Biryani", "Tender bone-in mutton sealed with aged basmati, mint, and browned onions.", "375.00", false, true, IMG_BIRYANI),
                dish("Biryani & Pulao", "Egg Dum Biryani", "Spiced boiled eggs layered with saffron rice and burhani raita.", "210.00", false, true, IMG_BIRYANI),
                dish("Tandoor & Kebabs", "Chicken Seekh Kebab", "Juicy minced chicken skewers seasoned with ginger, coriander, and garam masala.", "250.00", false, true, IMG_TANDOOR),
                dish("Tandoor & Kebabs", "Hara Bhara Veg Kebab", "Pan-seared spinach, green pea, and cottage cheese medallions.", "175.00", true, true, IMG_TANDOOR),
                dish("North Indian Curries", "Chicken Rogan Josh", "Slow-braised chicken in aromatic Kashmiri fennel and cardamom gravy.", "295.00", false, true, IMG_CURRY),
                dish("Beverages & Lassi", "Mint Jeera Chaas", "Spiced buttermilk infused with fresh mint and roasted cumin.", "50.00", true, true, IMG_SNACKS),
                dish("Desserts & Mithai", "Shahi Tukda", "Crisp saffron-soaked bread pudding topped with rabri and pistachios.", "125.00", true, true, IMG_SNACKS),
                dish("Biryani & Pulao", "Awadhi Jackfruit Biryani", "Chef seasonal tender jackfruit dum biryani with rosewater & saffron.", "265.00", true, false, IMG_BIRYANI)
        ));

        // 5. Deccan Darbar Kitchen (Pune, Dedicated Approved Owner Kitchen) — 10 dishes
        added += seedMenuForRestaurant(restaurantsByName, categories, OWNER_RESTAURANT_NAME, List.of(
                dish("North Indian Curries", "Puneri Veg Special Thali", "Two sabzis, dal fry, two rotis, jeera rice, papad, pickle, and gulab jamun.", "230.00", true, true, IMG_CURRY),
                dish("North Indian Curries", "Kaju Paneer Masala", "Roasted cashews and paneer cubes in rich mildly spiced onion-tomato gravy.", "260.00", true, true, IMG_CURRY),
                dish("Biryani & Pulao", "Deccan Veg Tawa Pulao", "Mumbai-Pune street style spiced vegetable basmati rice with roasted papad.", "165.00", true, true, IMG_BIRYANI),
                dish("Biryani & Pulao", "Deccan Chicken Fry Biryani", "Spicy roasted chicken pieces layered over aromatic saffron biryani rice.", "295.00", false, true, IMG_BIRYANI),
                dish("Street Food & Chaat", "Puneri Misal Pav", "Sprouted moth-bean curry topped with crunchy farsan, onion, lemon, and two pavs.", "115.00", true, true, IMG_SNACKS),
                dish("Street Food & Chaat", "Amul Butter Pav Bhaji", "Mashed spiced vegetable medley served with two toasted butter pavs.", "145.00", true, true, IMG_SNACKS),
                dish("Tandoor & Kebabs", "Malai Broccoli Tandoor", "Creamy cardamom-marinated broccoli florets roasted crisp in tandoor.", "195.00", true, true, IMG_TANDOOR),
                dish("Breads & Rice", "Jowar Bhakri Pair", "Two wholesome hand-patted sorghum flatbreads served with thecha.", "75.00", true, true, IMG_CURRY),
                dish("Desserts & Mithai", "Hot Gulab Jamun (2 pcs)", "Soft khoya dumplings steeped in warm rose-cardamom sugar syrup.", "80.00", true, true, IMG_SNACKS),
                dish("Desserts & Mithai", "Puran Poli with Ghee", "Traditional Maharashtrian sweet lentil flatbread (festive batch sold out).", "120.00", true, false, IMG_SNACKS)
        ));

        return added;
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
            if (foodItemRepository.existsByRestaurant_IdAndNameIgnoreCase(restaurant.getId(), dish.name())) {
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
