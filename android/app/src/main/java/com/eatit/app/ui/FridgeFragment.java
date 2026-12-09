package com.eatit.app.ui;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.graphics.Color;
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
import com.eatit.app.util.DateUtils;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import java.util.*;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class FridgeFragment extends Fragment {

    private RecyclerView rv;
    private View errorPanel;
    private TextView tvError;
    private SessionManager session;
    private final List<FridgeItemDto> items = new ArrayList<>();
    private final List<ProductDto> catalog = new ArrayList<>();
    private FridgeAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_fridge, container, false);
        session = new SessionManager(requireContext());
        rv = v.findViewById(R.id.rvFridge);
        errorPanel = v.findViewById(R.id.errorPanel);
        tvError = v.findViewById(R.id.tvError);
        v.findViewById(R.id.btnRetry).setOnClickListener(x -> loadAll());

        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new FridgeAdapter();
        rv.setAdapter(adapter);

        FloatingActionButton fab = v.findViewById(R.id.fabAdd);
        fab.setOnClickListener(x -> openAddDialog());

        loadAll();
        return v;
    }

    private void loadAll() {
        errorPanel.setVisibility(View.GONE);
        ApiClient.getApi(requireContext()).getProducts().enqueue(new Callback<List<ProductDto>>() {
            @Override
            public void onResponse(Call<List<ProductDto>> call, Response<List<ProductDto>> res) {
                if (res.isSuccessful() && res.body() != null) {
                    catalog.clear();
                    catalog.addAll(res.body());
                }
            }
            @Override
            public void onFailure(Call<List<ProductDto>> call, Throwable t) {
                showError("Справочник временно недоступен");
            }
        });

        ApiClient.getApi(requireContext()).getFridge(session.getUserId()).enqueue(new Callback<List<FridgeItemDto>>() {
            @Override
            public void onResponse(Call<List<FridgeItemDto>> call, Response<List<FridgeItemDto>> res) {
                if (res.isSuccessful() && res.body() != null) {
                    items.clear();
                    items.addAll(res.body());
                    adapter.notifyDataSetChanged();
                } else {
                    showError("Не удалось загрузить данные. Попробуйте позже");
                }
            }

            @Override
            public void onFailure(Call<List<FridgeItemDto>> call, Throwable t) {
                showError("Не удалось подключиться к серверу. Проверьте подключение к интернету");
            }
        });
    }

    private void showError(String msg) {
        if (!isAdded()) return;
        errorPanel.setVisibility(View.VISIBLE);
        tvError.setText(msg);
    }

    private void openAddDialog() {
        View dv = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_fridge, null);
        Spinner spProducts = dv.findViewById(R.id.spProducts);
        EditText etCustom = dv.findViewById(R.id.etCustomName);
        EditText etQty = dv.findViewById(R.id.etQty);
        Spinner spUnit = dv.findViewById(R.id.spUnit);
        Button btnPickDate = dv.findViewById(R.id.btnPickDate);

        List<String> prodNames = new ArrayList<>();
        prodNames.add("— Выберите продукт —");
        for (ProductDto p : catalog) prodNames.add(p.toString());
        spProducts.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, prodNames));

        String[] unitCodes = {"G", "KG", "ML", "L", "PCS"};
        String[] unitLabels = {"г", "кг", "мл", "л", "шт"};
        spUnit.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, unitLabels));

        spProducts.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                if (pos > 0) {
                    ProductDto p = catalog.get(pos - 1);
                    for (int i = 0; i < unitCodes.length; i++) {
                        if (unitCodes[i].equals(p.defaultUnit)) spUnit.setSelection(i);
                    }
                }
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        if (!session.getDraftName().isEmpty()) etCustom.setText(session.getDraftName());
        if (!session.getDraftQty().isEmpty()) etQty.setText(session.getDraftQty());
        final String[] selectedIsoDate = {session.getDraftDate().isEmpty() ? null : session.getDraftDate()};
        if (selectedIsoDate[0] != null) {
            btnPickDate.setText("До: " + DateUtils.toDisplayDate(selectedIsoDate[0]));
        }

        btnPickDate.setOnClickListener(x -> {
            Calendar cal = Calendar.getInstance();
            new DatePickerDialog(requireContext(), (dp, y, m, d) -> {
                selectedIsoDate[0] = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d);
                btnPickDate.setText("До: " + DateUtils.toDisplayDate(selectedIsoDate[0]));
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
        });

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle("Добавить продукт")
                .setView(dv)
                .setPositiveButton("Сохранить", null)
                .setNegativeButton("Отмена", (d, w) -> session.clearFridgeDraft())
                .create();

        dialog.setOnShowListener(di -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(btn -> {
            int pos = spProducts.getSelectedItemPosition();
            String customName = etCustom.getText().toString().trim();
            String qtyStr = etQty.getText().toString().trim();

            if (pos == 0 && customName.isEmpty()) {
                etCustom.setError("Выберите или введите продукт");
                return;
            }
            if (qtyStr.isEmpty()) {
                etQty.setError("Укажите количество");
                return;
            }
            double qty;
            try {
                qty = Double.parseDouble(qtyStr);
                if (qty <= 0) throw new NumberFormatException();
            } catch (NumberFormatException e) {
                etQty.setError("Введите число > 0");
                return;
            }

            String productId = pos > 0 ? catalog.get(pos - 1).productId : null;
            String unit = unitCodes[spUnit.getSelectedItemPosition()];

            session.saveFridgeDraft(customName, qtyStr, selectedIsoDate[0] != null ? selectedIsoDate[0] : "");

            ApiClient.getApi(requireContext())
                    .addFridgeItem(session.getUserId(), new AddFridgeItemRequest(productId, customName, qty, unit, selectedIsoDate[0]))
                    .enqueue(new Callback<FridgeItemDto>() {
                        @Override
                        public void onResponse(Call<FridgeItemDto> call, Response<FridgeItemDto> res) {
                            if (res.isSuccessful() && res.body() != null) {
                                session.clearFridgeDraft();
                                if (res.body().expiryAutoFilled) {
                                    Toast.makeText(requireContext(),
                                            "Срок годности не указан — подставлен стандартный срок из справочника",
                                            Toast.LENGTH_LONG).show();
                                } else {
                                    Toast.makeText(requireContext(), "Продукт сохранён", Toast.LENGTH_SHORT).show();
                                }
                                dialog.dismiss();
                                loadAll();
                            } else {
                                Toast.makeText(requireContext(), "Не удалось сохранить данные. Попробуйте позже", Toast.LENGTH_LONG).show();
                            }
                        }

                        @Override
                        public void onFailure(Call<FridgeItemDto> call, Throwable t) {
                            new AlertDialog.Builder(requireContext())
                                    .setTitle("Нет соединения")
                                    .setMessage("Не удалось подключиться к серверу. Проверьте подключение к интернету.")
                                    .setPositiveButton("Повторить", (d2, w2) -> btn.performClick())
                                    .setNegativeButton("Оставить форму", null)
                                    .show();
                        }
                    });
        }));

        dialog.show();
    }

    private class FridgeAdapter extends RecyclerView.Adapter<FridgeAdapter.VH> {
        class VH extends RecyclerView.ViewHolder {
            TextView tvName, tvStatus, tvDetails;
            Button btnEdit, btnDel;
            VH(View v) {
                super(v);
                tvName = v.findViewById(R.id.tvName);
                tvStatus = v.findViewById(R.id.tvStatus);
                tvDetails = v.findViewById(R.id.tvDetails);
                btnEdit = v.findViewById(R.id.btnEditQty);
                btnDel = v.findViewById(R.id.btnDelete);
            }
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_fridge, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            FridgeItemDto item = items.get(position);
            h.tvName.setText(item.productName);
            h.tvDetails.setText("Количество: " + DateUtils.formatQty(item.quantity) + " " + item.unitLabel
                    + "\nГоден до: " + DateUtils.toDisplayDate(item.expiryDate));

            if (item.isExpired) {
                h.tvStatus.setText("ПРОСРОЧЕНО");
                h.tvStatus.setBackgroundColor(Color.parseColor("#FFCDD2"));
                h.tvStatus.setTextColor(Color.parseColor("#B71C1C"));
            } else if (item.isExpiring) {
                h.tvStatus.setText("ИСТЕКАЕТ (" + item.daysLeft + " дн.)");
                h.tvStatus.setBackgroundColor(Color.parseColor("#FFE0B2"));
                h.tvStatus.setTextColor(Color.parseColor("#E65100"));
            } else {
                h.tvStatus.setText("СВЕЖЕЕ");
                h.tvStatus.setBackgroundColor(Color.parseColor("#C8E6C9"));
                h.tvStatus.setTextColor(Color.parseColor("#1B5E20"));
            }

            h.btnEdit.setOnClickListener(v -> {
                EditText et = new EditText(requireContext());
                et.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
                et.setText(DateUtils.formatQty(item.quantity));
                new AlertDialog.Builder(requireContext())
                        .setTitle("Изменить количество (" + item.unitLabel + ")")
                        .setView(et)
                        .setPositiveButton("Сохранить", (d, w) -> {
                            try {
                                double q = Double.parseDouble(et.getText().toString().trim());
                                ApiClient.getApi(requireContext())
                                        .updateFridgeQty(session.getUserId(), item.fridgeItemId, new UpdateFridgeQuantityRequest(q))
                                        .enqueue(new Callback<FridgeItemDto>() {
                                            @Override public void onResponse(Call<FridgeItemDto> c, Response<FridgeItemDto> r) { loadAll(); }
                                            @Override public void onFailure(Call<FridgeItemDto> c, Throwable t) {
                                                Toast.makeText(requireContext(), "Ошибка сохранения", Toast.LENGTH_SHORT).show();
                                            }
                                        });
                            } catch (Exception e) {
                                Toast.makeText(requireContext(), "Некорректное число", Toast.LENGTH_SHORT).show();
                            }
                        })
                        .setNegativeButton("Отмена", null)
                        .show();
            });

            h.btnDel.setOnClickListener(v -> new AlertDialog.Builder(requireContext())
                    .setTitle("Удаление продукта")
                    .setMessage("Удалить «" + item.productName + "» из холодильника?")
                    .setPositiveButton("Удалить", (d, w) -> ApiClient.getApi(requireContext())
                            .deleteFridgeItem(session.getUserId(), item.fridgeItemId)
                            .enqueue(new Callback<Void>() {
                                @Override public void onResponse(Call<Void> c, Response<Void> r) { loadAll(); }
                                @Override public void onFailure(Call<Void> c, Throwable t) {
                                    Toast.makeText(requireContext(), "Ошибка удаления", Toast.LENGTH_SHORT).show();
                                }
                            }))
                    .setNegativeButton("Отмена", null)
                    .show());
        }

        @Override
        public int getItemCount() { return items.size(); }
    }
}