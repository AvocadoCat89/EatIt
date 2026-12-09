package com.eatit.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.eatit.app.R;
import com.eatit.app.model.Models.*;
import com.eatit.app.network.ApiClient;
import com.eatit.app.storage.SessionManager;
import com.google.gson.Gson;
import java.util.*;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RecipesFragment extends Fragment {

    private EditText etSearch;
    private Spinner spMethod, spMaxTime;
    private CheckBox cbPrioritize, cbIncludeExpired;
    private View errorPanel;
    private TextView tvError, tvEmpty;
    private RecyclerView rv;
    private SessionManager session;
    private final List<RecipeDto> recipes = new ArrayList<>();
    private RecipeAdapter adapter;

    private final String[] methodCodes = {null, "BOIL", "FRY", "BAKE", "STEW", "RAW"};
    private final String[] methodLabels = {"Любой способ", "Варка", "Жарка", "Запекание", "Тушение", "Без термообработки"};
    private final Integer[] timeValues = {null, 15, 30, 45};
    private final String[] timeLabels = {"Любое время", "До 15 мин", "До 30 мин", "До 45 мин"};

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_recipes, container, false);
        session = new SessionManager(requireContext());
        etSearch = v.findViewById(R.id.etSearch);
        spMethod = v.findViewById(R.id.spMethod);
        spMaxTime = v.findViewById(R.id.spMaxTime);
        cbPrioritize = v.findViewById(R.id.cbPrioritize);
        cbIncludeExpired = v.findViewById(R.id.cbIncludeExpired);
        errorPanel = v.findViewById(R.id.errorPanel);
        tvError = v.findViewById(R.id.tvError);
        tvEmpty = v.findViewById(R.id.tvEmpty);
        rv = v.findViewById(R.id.rvRecipes);

        spMethod.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, methodLabels));
        spMaxTime.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, timeLabels));

        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new RecipeAdapter();
        rv.setAdapter(adapter);

        v.findViewById(R.id.btnSearch).setOnClickListener(x -> loadRecipes());
        v.findViewById(R.id.btnRetry).setOnClickListener(x -> loadRecipes());
        cbPrioritize.setOnCheckedChangeListener((b, c) -> loadRecipes());
        cbIncludeExpired.setOnCheckedChangeListener((b, c) -> loadRecipes());

        AdapterView.OnItemSelectedListener spListener = new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View vw, int pos, long id) { loadRecipes(); }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        };
        spMethod.setOnItemSelectedListener(spListener);
        spMaxTime.setOnItemSelectedListener(spListener);

        return v;
    }

    private void loadRecipes() {
        errorPanel.setVisibility(View.GONE);
        tvEmpty.setVisibility(View.GONE);

        String q = etSearch.getText().toString().trim();
        String method = methodCodes[spMethod.getSelectedItemPosition()];
        Integer maxTime = timeValues[spMaxTime.getSelectedItemPosition()];

        ApiClient.getApi(requireContext())
                .matchRecipes(session.getUserId(), q.isEmpty() ? null : q, method, maxTime,
                        cbPrioritize.isChecked(), cbIncludeExpired.isChecked())
                .enqueue(new Callback<List<RecipeDto>>() {
                    @Override
                    public void onResponse(Call<List<RecipeDto>> call, Response<List<RecipeDto>> res) {
                        if (!isAdded()) return;
                        if (res.isSuccessful() && res.body() != null) {
                            recipes.clear();
                            recipes.addAll(res.body());
                            adapter.notifyDataSetChanged();
                            tvEmpty.setVisibility(recipes.isEmpty() ? View.VISIBLE : View.GONE);
                        } else {
                            showError("Не удалось подобрать рецепты. Попробуйте позже");
                        }
                    }

                    @Override
                    public void onFailure(Call<List<RecipeDto>> call, Throwable t) {
                        if (!isAdded()) return;
                        showError("Не удалось подключиться к серверу. Проверьте подключение к интернету");
                    }
                });
    }

    private void showError(String msg) {
        errorPanel.setVisibility(View.VISIBLE);
        tvError.setText(msg);
    }

    private class RecipeAdapter extends RecyclerView.Adapter<RecipeAdapter.VH> {
        class VH extends RecyclerView.ViewHolder {
            TextView tvTitle, tvMeta, tvPriority;
            VH(View v) {
                super(v);
                tvTitle = v.findViewById(R.id.tvTitle);
                tvMeta = v.findViewById(R.id.tvMeta);
                tvPriority = v.findViewById(R.id.tvPriority);
            }
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_recipe, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            RecipeDto r = recipes.get(pos);
            h.tvTitle.setText(r.title);
            h.tvMeta.setText(r.cookingMethodLabel + " • " + r.cookTimeMin + " мин • Есть дома: "
                    + r.matchedCount + " из " + r.totalIngredients);

            if (r.priorityNotes != null && !r.priorityNotes.isEmpty()) {
                h.tvPriority.setVisibility(View.VISIBLE);
                h.tvPriority.setText("Использовать в первую очередь: " + String.join(", ", r.priorityNotes));
            } else {
                h.tvPriority.setVisibility(View.GONE);
            }

            h.itemView.setOnClickListener(v -> {
                Intent i = new Intent(requireContext(), RecipeDetailActivity.class);
                i.putExtra("recipe_json", new Gson().toJson(r));
                startActivity(i);
            });
        }

        @Override
        public int getItemCount() { return recipes.size(); }
    }
}