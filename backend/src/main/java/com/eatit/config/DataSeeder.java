package com.eatit.config;


import com.eatit.model.entity.*;
import com.eatit.model.enums.*;
import com.eatit.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepo;
    private final UserSettingsRepository settingsRepo;
    private final ProductRepository productRepo;
    private final FridgeItemRepository fridgeRepo;
    private final RecipeRepository recipeRepo;

    public DataSeeder(UserRepository userRepo, UserSettingsRepository settingsRepo,
                      ProductRepository productRepo, FridgeItemRepository fridgeRepo,
                      RecipeRepository recipeRepo) {
        this.userRepo = userRepo;
        this.settingsRepo = settingsRepo;
        this.productRepo = productRepo;
        this.fridgeRepo = fridgeRepo;
        this.recipeRepo = recipeRepo;
    }

    @Override
    public void run(String... args) {
        if (userRepo.count() > 0) return;

        User user = new User();
        user.setUsername("user");
        user.setPassword("1234");
        user.setRole(Role.USER);
        user = userRepo.save(user);
        settingsRepo.save(new UserSettings(user.getUserId(), 3));

        User admin = new User();
        admin.setUsername("admin");
        admin.setPassword("admin");
        admin.setRole(Role.ADMIN);
        admin = userRepo.save(admin);
        settingsRepo.save(new UserSettings(admin.getUserId(), 3));

        Product milk = addProd("Молоко", 5, Unit.ML);
        Product eggs = addProd("Яйца", 14, Unit.PCS);
        Product flour = addProd("Мука пшеничная", 180, Unit.G);
        Product butter = addProd("Сливочное масло", 20, Unit.G);
        Product cheese = addProd("Сыр твёрдый", 14, Unit.G);
        Product chicken = addProd("Куриное филе", 4, Unit.G);
        Product pasta = addProd("Макароны", 365, Unit.G);
        Product tomato = addProd("Помидоры", 7, Unit.G);
        Product cucumber = addProd("Огурцы", 7, Unit.G);
        Product sourCream = addProd("Сметана", 7, Unit.G);
        Product yogurt = addProd("Греческий йогурт", 7, Unit.G);
        Product cottage = addProd("Творог", 5, Unit.G);
        Product sugar = addProd("Сахар", 365, Unit.G);
        Product potato = addProd("Картофель", 30, Unit.G);
        Product onion = addProd("Лук репчатый", 30, Unit.G);
        Product carrot = addProd("Морковь", 21, Unit.G);
        Product rice = addProd("Рис", 365, Unit.G);
        Product bread = addProd("Хлеб", 4, Unit.PCS);
        Product ham = addProd("Ветчина", 7, Unit.G);
        Product sausage = addProd("Сосиски", 7, Unit.PCS);
        Product kefir = addProd("Кефир", 5, Unit.ML);
        Product mushrooms = addProd("Шампиньоны", 5, Unit.G);

        // Наполняем холодильник user так, чтобы сразу были видны все правила (BR-3, BR-4, TBD-10)
        LocalDate today = LocalDate.now();
        addFridge(user, milk, "500", Unit.ML, today.plusDays(1));     // Истекает завтра!
        addFridge(user, milk, "1000", Unit.ML, today.plusDays(5));    // Вторая пачка того же типа (BR-4)
        addFridge(user, cottage, "300", Unit.G, today.plusDays(2));   // Истекает через 2 дня
        addFridge(user, eggs, "10", Unit.PCS, today.plusDays(10));    // Свежее
        addFridge(user, cheese, "250", Unit.G, today.plusDays(6));    // Свежее
        addFridge(user, kefir, "400", Unit.ML, today.minusDays(1));   // Просрочен вчера (TBD-10)

        // Рецепты с заменами
        Recipe omelette = new Recipe();
        omelette.setTitle("Омлет с сыром");
        omelette.setCookTimeMin(10);
        omelette.setCookingMethod(CookingMethod.FRY);
        omelette.setBaseServings(2);
        omelette.setInstructions("1. Взбейте яйца с молоком.\n2. Вылейте на разогретую сковороду со сливочным маслом.\n3. Посыпьте тёртым сыром и готовьте 5 минут под крышкой.");
        addIng(omelette, eggs, "4", Unit.PCS);
        addIng(omelette, milk, "150", Unit.ML, kefir);
        addIng(omelette, cheese, "60", Unit.G);
        addIng(omelette, butter, "15", Unit.G);
        recipeRepo.save(omelette);

        Recipe syrniki = new Recipe();
        syrniki.setTitle("Творожные сырники");
        syrniki.setCookTimeMin(20);
        syrniki.setCookingMethod(CookingMethod.FRY);
        syrniki.setBaseServings(2);
        syrniki.setInstructions("1. Разомните творог с яйцом, сахаром и мукой.\n2. Сформируйте лепёшки и обжарьте с двух сторон до золотистой корочки.\n3. Подавайте со сметаной или йогуртом.");
        addIng(syrniki, cottage, "250", Unit.G);
        addIng(syrniki, eggs, "1", Unit.PCS);
        addIng(syrniki, flour, "60", Unit.G);
        addIng(syrniki, sugar, "30", Unit.G);
        addIng(syrniki, sourCream, "50", Unit.G, yogurt);
        recipeRepo.save(syrniki);

        Recipe pancakes = new Recipe();
        pancakes.setTitle("Домашние блины на молоке");
        pancakes.setCookTimeMin(25);
        pancakes.setCookingMethod(CookingMethod.FRY);
        pancakes.setBaseServings(4);
        pancakes.setInstructions("1. Смешайте яйца, сахар, муку и молоко до однородного теста.\n2. Жарьте тонкие блины на разогретой сковороде по 1–2 минуты с каждой стороны.");
        addIng(pancakes, milk, "400", Unit.ML, kefir);
        addIng(pancakes, eggs, "2", Unit.PCS);
        addIng(pancakes, flour, "200", Unit.G);
        addIng(pancakes, sugar, "40", Unit.G);
        recipeRepo.save(pancakes);

        Recipe pastaChicken = new Recipe();
        pastaChicken.setTitle("Паста с курицей и грибами");
        pastaChicken.setCookTimeMin(25);
        pastaChicken.setCookingMethod(CookingMethod.STEW);
        pastaChicken.setBaseServings(2);
        pastaChicken.setInstructions("1. Отварите макароны.\n2. Обжарьте куриное филе с луком и шампиньонами, добавьте сметану и тушите 10 минут.\n3. Перемешайте с пастой и сыром.");
        addIng(pastaChicken, pasta, "200", Unit.G);
        addIng(pastaChicken, chicken, "300", Unit.G);
        addIng(pastaChicken, mushrooms, "150", Unit.G);
        addIng(pastaChicken, sourCream, "100", Unit.G, yogurt);
        addIng(pastaChicken, cheese, "50", Unit.G);
        recipeRepo.save(pastaChicken);

        Recipe salad = new Recipe();
        salad.setTitle("Лёгкий овощной салат");
        salad.setCookTimeMin(10);
        salad.setCookingMethod(CookingMethod.RAW);
        salad.setBaseServings(2);
        salad.setInstructions("1. Нарежьте помидоры, огурцы и лук.\n2. Заправьте сметаной или йогуртом и перемешайте.");
        addIng(salad, tomato, "200", Unit.G);
        addIng(salad, cucumber, "150", Unit.G);
        addIng(salad, onion, "50", Unit.G);
        addIng(salad, sourCream, "50", Unit.G, yogurt);
        recipeRepo.save(salad);

        Recipe toast = new Recipe();
        toast.setTitle("Горячие бутерброды с ветчиной и сыром");
        toast.setCookTimeMin(12);
        toast.setCookingMethod(CookingMethod.BAKE);
        toast.setBaseServings(2);
        toast.setInstructions("1. Выложите ветчину и сыр на ломтики хлеба.\n2. Запекайте в духовке при 180°C 8–10 минут.");
        addIng(toast, bread, "4", Unit.PCS);
        addIng(toast, ham, "100", Unit.G, sausage);
        addIng(toast, cheese, "80", Unit.G);
        recipeRepo.save(toast);

        Recipe soup = new Recipe();
        soup.setTitle("Куриный суп с картофелем");
        soup.setCookTimeMin(40);
        soup.setCookingMethod(CookingMethod.BOIL);
        soup.setBaseServings(4);
        soup.setInstructions("1. Сварите куриный бульон из филе (20 минут).\n2. Добавьте нарезанный картофель, морковь и лук, варите ещё 15–20 минут.");
        addIng(soup, chicken, "350", Unit.G);
        addIng(soup, potato, "400", Unit.G);
        addIng(soup, carrot, "100", Unit.G);
        addIng(soup, onion, "80", Unit.G);
        recipeRepo.save(soup);

        Recipe riceBowl = new Recipe();
        riceBowl.setTitle("Рис с курицей и овощами");
        riceBowl.setCookTimeMin(30);
        riceBowl.setCookingMethod(CookingMethod.STEW);
        riceBowl.setBaseServings(2);
        riceBowl.setInstructions("1. Отварите рис до готовности.\n2. Обжарьте курицу с морковью, луком и помидорами, соедините с рисом.");
        addIng(riceBowl, rice, "180", Unit.G);
        addIng(riceBowl, chicken, "250", Unit.G);
        addIng(riceBowl, carrot, "80", Unit.G);
        addIng(riceBowl, tomato, "120", Unit.G);
        recipeRepo.save(riceBowl);
    }

    private Product addProd(String name, int days, Unit unit) {
        Product p = new Product();
        p.setName(name);
        p.setDefaultShelfLifeDays(days);
        p.setDefaultUnit(unit);
        return productRepo.save(p);
    }

    private void addFridge(User user, Product prod, String qty, Unit unit, LocalDate exp) {
        FridgeItem fi = new FridgeItem();
        fi.setUser(user);
        fi.setProduct(prod);
        fi.setQuantity(new BigDecimal(qty));
        fi.setUnit(unit);
        fi.setExpiryDate(exp);
        fi.setExpirySource(ExpirySource.USER);
        fridgeRepo.save(fi);
    }

    private void addIng(Recipe recipe, Product prod, String qty, Unit unit, Product... subs) {
        RecipeIngredient ri = new RecipeIngredient();
        ri.setRecipe(recipe);
        ri.setProduct(prod);
        ri.setQuantity(new BigDecimal(qty));
        ri.setUnit(unit);
        for (Product subProd : List.of(subs)) {
            IngredientSubstitution sub = new IngredientSubstitution();
            sub.setRecipeIngredient(ri);
            sub.setProduct(subProd);
            ri.getSubstitutions().add(sub);
        }
        recipe.getIngredients().add(ri);
    }
}