package com.eatit.app.ui;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.eatit.app.R;
import com.eatit.app.model.Models.*;
import com.eatit.app.network.ApiClient;
import com.eatit.app.storage.SessionManager;
import java.util.*;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SettingsFragment extends Fragment {

    private SessionManager session;
    private EditText etThreshold;
    private Spinner spExcludeProd;
    private LinearLayout llExcluded;
    private final List<ProductDto> allProducts = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_settings, container, false);
        session = new SessionManager(requireContext());

        TextView tvUser = v.findViewById(R.id.tvUserInfo);
        tvUser.setText("Профиль: " + session.getUsername() + " (" + session.getRole() + ")");

        etThreshold = v.findViewById(R.id.etThreshold);
        etThreshold.setText(String.valueOf(session.getThresholdDays()));
        spExcludeProd = v.findViewById(R.id.spExcludeProd);
        llExcluded = v.findViewById(R.id.llExcluded);

        v.findViewById(R.id.btnSaveThreshold).setOnClickListener(x -> {
            try {
                int days = Integer.parseInt(etThreshold.getText().toString().trim());
                ApiClient.getApi(requireContext()).updateSettings(session.getUserId(), new SettingsDto(days))
                        .enqueue(new Callback<SettingsDto>() {
                            @Override public void onResponse(Call<SettingsDto> c, Response<SettingsDto> r) {
                                if (r.isSuccessful()) {
                                    session.setThresholdDays(days);
                                    Toast.makeText(requireContext(), "Порог сохранён", Toast.LENGTH_SHORT).show();
                                }
                            }
                            @Override public void onFailure(Call<SettingsDto> c, Throwable t) {}
                        });
            } catch (Exception e) {
                Toast.makeText(requireContext(), "Введите целое число >= 0", Toast.LENGTH_SHORT).show();
            }
        });

        v.findViewById(R.id.btnAddExcluded).setOnClickListener(x -> {
            int pos = spExcludeProd.getSelectedItemPosition();
            if (pos >= 0 && pos < allProducts.size()) {
                ApiClient.getApi(requireContext()).addExcluded(session.getUserId(), allProducts.get(pos).productId)
                        .enqueue(new Callback<Void>() {
                            @Override public void onResponse(Call<Void> c, Response<Void> r) { loadExcluded(); }
                            @Override public void onFailure(Call<Void> c, Throwable t) {}
                        });
            }
        });

        v.findViewById(R.id.btnHelp).setOnClickListener(x -> new AlertDialog.Builder(requireContext())
                .setTitle("Справка eatIT (DOC-1)")
                .setMessage("1. Холодильник: добавляйте продукты с количеством и сроком годности. Если срок не указан — подставится стандартный.\n\n"
                        + "2. Рецепты: система автоматически ставит в приоритет продукты с истекающим сроком и показывает, что нужно использовать первым.\n\n"
                        + "3. Готовка: внутри рецепта можно менять число порций, запускать встроенный таймер и списывать продукты.\n\n"
                        + "4. Меню и покупки: добавьте рецепты на дни недели и нажмите «Сформировать список покупок» — учтутся домашние остатки.")
                .setPositiveButton("Понятно", null)
                .show());

        View adminPanel = v.findViewById(R.id.adminPanel);
        if (session.isAdmin()) {
            adminPanel.setVisibility(View.VISIBLE);
            v.findViewById(R.id.btnAdminAddRecipe).setOnClickListener(x -> openAdminAddRecipeDialog());
            v.findViewById(R.id.btnAdminMetrics).setOnClickListener(x -> loadAdminMetrics());
        }

        v.findViewById(R.id.btnLogout).setOnClickListener(x -> {
            session.logout();
            startActivity(new Intent(requireContext(), LoginActivity.class));
            requireActivity().finish();
        });

        loadProductsAndExcluded();
        return v;
    }

    private void loadProductsAndExcluded() {
        ApiClient.getApi(requireContext()).getProducts().enqueue(new Callback<List<ProductDto>>() {
            @Override
            public void onResponse(Call<List<ProductDto>> c, Response<List<ProductDto>> r) {
                if (!isAdded() || r.body() == null) return;
                allProducts.clear();
                allProducts.addAll(r.body());
                List<String> names = new ArrayList<>();
                for (ProductDto p : allProducts) names.add(p.name);
                spExcludeProd.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, names));
            }
            @Override public void onFailure(Call<List<ProductDto>> c, Throwable t) {}
        });
        loadExcluded();
    }

    private void loadExcluded() {
        ApiClient.getApi(requireContext()).getExcluded(session.getUserId()).enqueue(new Callback<List<ProductDto>>() {
            @Override
            public void onResponse(Call<List<ProductDto>> c, Response<List<ProductDto>> r) {
                if (!isAdded() || r.body() == null) return;
                llExcluded.removeAllViews();
                for (ProductDto p : r.body()) {
                    LinearLayout row = new LinearLayout(requireContext());
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    TextView tv = new TextView(requireContext());
                    tv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    tv.setText("🚫 " + p.name);
                    Button btnDel = new Button(requireContext());
                    btnDel.setText("Убрать");
                    btnDel.setOnClickListener(v -> ApiClient.getApi(requireContext())
                            .removeExcluded(session.getUserId(), p.productId)
                            .enqueue(new Callback<Void>() {
                                @Override public void onResponse(Call<Void> c2, Response<Void> r2) { loadExcluded(); }
                                @Override public void onFailure(Call<Void> c2, Throwable t2) {}
                            }));
                    row.addView(tv);
                    row.addView(btnDel);
                    llExcluded.addView(row);
                }
            }
            @Override public void onFailure(Call<List<ProductDto>> c, Throwable t) {}
        });
    }

    private void openAdminAddRecipeDialog() {
        if (allProducts.isEmpty()) return;
        LinearLayout layout = new LinearLayout(requireContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 20, 40, 10);

        EditText etTitle = new EditText(requireContext());
        etTitle.setHint("Название рецепта");
        EditText etTime = new EditText(requireContext());
        etTime.setHint("Время (мин)");
        etTime.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        EditText etInstr = new EditText(requireContext());
        etInstr.setHint("Инструкция приготовления");

        List<String> prodNames = new ArrayList<>();
        for (ProductDto p : allProducts) prodNames.add(p.toString());

        Spinner spIng = new Spinner(requireContext());
        spIng.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, prodNames));
        EditText etIngQty = new EditText(requireContext());
        etIngQty.setHint("Количество ингредиента");
        etIngQty.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);

        Spinner spSub = new Spinner(requireContext());
        List<String> subNames = new ArrayList<>();
        subNames.add("Без замены");
        subNames.addAll(prodNames);
        spSub.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, subNames));

        layout.addView(etTitle);
        layout.addView(etTime);
        layout.addView(etInstr);
        layout.addView(spIng);
        layout.addView(etIngQty);
        layout.addView(spSub);

        new AlertDialog.Builder(requireContext())
                .setTitle("Новый рецепт (Админ)")
                .setView(layout)
                .setPositiveButton("Сохранить", (d, w) -> {
                    try {
                        ProductDto mainProd = allProducts.get(spIng.getSelectedItemPosition());
                        double qty = Double.parseDouble(etIngQty.getText().toString().trim());
                        int time = Integer.parseInt(etTime.getText().toString().trim());
                        List<String> subs = new ArrayList<>();
                        if (spSub.getSelectedItemPosition() > 0) {
                            subs.add(allProducts.get(spSub.getSelectedItemPosition() - 1).productId);
                        }
                        CreateRecipeRequest req = new CreateRecipeRequest(
                                etTitle.getText().toString().trim(),
                                time,
                                "FRY",
                                2,
                                etInstr.getText().toString().trim(),
                                List.of(new CreateIngredientReq(mainProd.productId, qty, mainProd.defaultUnit, subs))
                        );
                        ApiClient.getApi(requireContext()).createRecipe(session.getUserId(), req)
                                .enqueue(new Callback<RecipeDto>() {
                                    @Override public void onResponse(Call<RecipeDto> c, Response<RecipeDto> r) {
                                        Toast.makeText(requireContext(), "Рецепт добавлен!", Toast.LENGTH_SHORT).show();
                                    }
                                    @Override public void onFailure(Call<RecipeDto> c, Throwable t) {}
                                });
                    } catch (Exception e) {
                        Toast.makeText(requireContext(), "Проверьте введённые поля", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void loadAdminMetrics() {
        ApiClient.getApi(requireContext()).getMetrics().enqueue(new Callback<MetricsDto>() {
            @Override
            public void onResponse(Call<MetricsDto> c, Response<MetricsDto> r) {
                if (!isAdded() || r.body() == null) return;
                MetricsDto m = r.body();
                new AlertDialog.Builder(requireContext())
                        .setTitle("Метрики бизнес-целей (SRS 4.3)")
                        .setMessage("Нажатий «Начать готовить» (MET-1): " + m.startCookingCount
                                + "\nСоздано списков покупок: " + m.shoppingListsCreated
                                + "\nВыполнено позиций покупок (MET-2): " + m.shoppingItemsChecked
                                + " из " + m.totalShoppingItems + " (" + m.shoppingCompletionPercent + "%)"
                                + "\nОшибок в журнале (LOG-1): " + m.errorCount)
                        .setPositiveButton("Закрыть", null)
                        .show();
            }
            @Override public void onFailure(Call<MetricsDto> c, Throwable t) {}
        });
    }
}