package com.eatit.app.ui;

import android.graphics.Paint;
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
import com.eatit.app.util.DateUtils;
import java.util.*;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MenuFragment extends Fragment {

    private LinearLayout llMenu, llShopping;
    private TextView tvProgress;
    private SessionManager session;
    private final String[] days = {"", "Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс"};

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_menu, container, false);
        session = new SessionManager(requireContext());
        llMenu = v.findViewById(R.id.llMenuEntries);
        llShopping = v.findViewById(R.id.llShoppingItems);
        tvProgress = v.findViewById(R.id.tvShoppingProgress);

        v.findViewById(R.id.btnGenerateShopping).setOnClickListener(x ->
                ApiClient.getApi(requireContext()).generateShoppingList(session.getUserId())
                        .enqueue(new Callback<List<ShoppingItemDto>>() {
                            @Override
                            public void onResponse(Call<List<ShoppingItemDto>> c, Response<List<ShoppingItemDto>> r) {
                                if (r.isSuccessful() && r.body() != null) {
                                    renderShopping(r.body());
                                    Toast.makeText(requireContext(), "Список покупок обновлён с учётом холодильника", Toast.LENGTH_SHORT).show();
                                }
                            }
                            @Override
                            public void onFailure(Call<List<ShoppingItemDto>> c, Throwable t) {
                                Toast.makeText(requireContext(), "Ошибка формирования списка", Toast.LENGTH_SHORT).show();
                            }
                        }));

        loadData();
        return v;
    }

    private void loadData() {
        ApiClient.getApi(requireContext()).getMenu(session.getUserId()).enqueue(new Callback<List<MenuEntryDto>>() {
            @Override
            public void onResponse(Call<List<MenuEntryDto>> c, Response<List<MenuEntryDto>> r) {
                if (isAdded() && r.isSuccessful() && r.body() != null) renderMenu(r.body());
            }
            @Override public void onFailure(Call<List<MenuEntryDto>> c, Throwable t) {}
        });

        ApiClient.getApi(requireContext()).getShoppingList(session.getUserId()).enqueue(new Callback<List<ShoppingItemDto>>() {
            @Override
            public void onResponse(Call<List<ShoppingItemDto>> c, Response<List<ShoppingItemDto>> r) {
                if (isAdded() && r.isSuccessful() && r.body() != null) renderShopping(r.body());
            }
            @Override public void onFailure(Call<List<ShoppingItemDto>> c, Throwable t) {}
        });
    }

    private void renderMenu(List<MenuEntryDto> entries) {
        llMenu.removeAllViews();
        if (entries.isEmpty()) {
            TextView tv = new TextView(requireContext());
            tv.setText("Меню пока пустое.");
            llMenu.addView(tv);
            return;
        }
        for (MenuEntryDto e : entries) {
            LinearLayout row = new LinearLayout(requireContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(12, 10, 12, 10);
            row.setBackgroundColor(0xFFFFFFFF);

            TextView tv = new TextView(requireContext());
            tv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            String day = (e.dayOfWeek >= 1 && e.dayOfWeek <= 7) ? days[e.dayOfWeek] : "?";
            tv.setText(day + " • " + e.recipeTitle + " (" + e.servings + " порц., " + e.cookTimeMin + " мин)");

            Button btnDel = new Button(requireContext());
            btnDel.setText("✕");
            btnDel.setOnClickListener(v -> ApiClient.getApi(requireContext())
                    .deleteMenuEntry(session.getUserId(), e.menuEntryId)
                    .enqueue(new Callback<Void>() {
                        @Override public void onResponse(Call<Void> c, Response<Void> r) { loadData(); }
                        @Override public void onFailure(Call<Void> c, Throwable t) {}
                    }));

            row.addView(tv);
            row.addView(btnDel);
            llMenu.addView(row);
        }
    }

    private void renderShopping(List<ShoppingItemDto> items) {
        llShopping.removeAllViews();
        if (items.isEmpty()) {
            tvProgress.setText("Список покупок пуст или всё уже есть дома.");
            return;
        }
        int checked = 0;
        for (ShoppingItemDto item : items) {
            if (item.isChecked) checked++;
            CheckBox cb = new CheckBox(requireContext());
            cb.setText(item.productName + " — " + DateUtils.formatQty(item.quantity) + " " + item.unitLabel);
            cb.setChecked(item.isChecked);
            if (item.isChecked) {
                cb.setPaintFlags(cb.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            }
            cb.setOnClickListener(v -> ApiClient.getApi(requireContext())
                    .toggleShoppingItem(session.getUserId(), item.shoppingItemId)
                    .enqueue(new Callback<ShoppingItemDto>() {
                        @Override public void onResponse(Call<ShoppingItemDto> c, Response<ShoppingItemDto> r) { loadData(); }
                        @Override public void onFailure(Call<ShoppingItemDto> c, Throwable t) {}
                    }));
            llShopping.addView(cb);
        }
        int pct = (checked * 100) / items.size();
        tvProgress.setText("Куплено: " + checked + " из " + items.size() + " (" + pct + "%)");
    }
}