package com.eatit.app.ui;

import android.app.AlertDialog;
import android.content.Context;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.eatit.app.R;
import com.eatit.app.model.Models.*;
import com.eatit.app.network.ApiClient;
import com.eatit.app.storage.SessionManager;
import com.eatit.app.util.DateUtils;
import com.google.gson.Gson;
import java.util.Locale;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RecipeDetailActivity extends AppCompatActivity {

    private RecipeDto recipe;
    private int servings;
    private TextView tvServings, tvIngredients, tvTimerDisplay;
    private EditText etTimerMinutes;
    private Button btnTimerStart;
    private SessionManager session;

    private CountDownTimer timer;
    private boolean timerRunning = false;
    private long millisLeft = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_recipe_detail);
        session = new SessionManager(this);

        String json = getIntent().getStringExtra("recipe_json");
        recipe = new Gson().fromJson(json, RecipeDto.class);
        servings = Math.max(1, recipe.baseServings);

        TextView tvTitle = findViewById(R.id.tvTitle);
        TextView tvMeta = findViewById(R.id.tvMeta);
        TextView tvPriority = findViewById(R.id.tvPriority);
        tvServings = findViewById(R.id.tvServings);
        tvIngredients = findViewById(R.id.tvIngredients);
        TextView tvInstructions = findViewById(R.id.tvInstructions);
        CheckBox cbDeduct = findViewById(R.id.cbDeductFridge);

        tvTitle.setText(recipe.title);
        tvMeta.setText(recipe.cookingMethodLabel + " • " + recipe.cookTimeMin + " мин");
        tvInstructions.setText(recipe.instructions);

        if (recipe.priorityNotes != null && !recipe.priorityNotes.isEmpty()) {
            tvPriority.setVisibility(View.VISIBLE);
            tvPriority.setText("Использовать в первую очередь: " + String.join(", ", recipe.priorityNotes));
        }

        findViewById(R.id.btnMinus).setOnClickListener(v -> {
            if (servings > 1) {
                servings--;
                renderIngredients();
            }
        });
        findViewById(R.id.btnPlus).setOnClickListener(v -> {
            servings++;
            renderIngredients();
        });
        renderIngredients();

        findViewById(R.id.btnStartCooking).setOnClickListener(v ->
                ApiClient.getApi(this).startCooking(session.getUserId(), recipe.recipeId,
                                new StartCookingRequest(servings, cbDeduct.isChecked()))
                        .enqueue(new Callback<StartCookingResponse>() {
                            @Override
                            public void onResponse(Call<StartCookingResponse> c, Response<StartCookingResponse> r) {
                                if (r.isSuccessful() && r.body() != null) {
                                    Toast.makeText(RecipeDetailActivity.this,
                                            r.body().message + " (списано позиций: " + r.body().deductedCount + ")",
                                            Toast.LENGTH_LONG).show();
                                }
                            }
                            @Override
                            public void onFailure(Call<StartCookingResponse> c, Throwable t) {
                                Toast.makeText(RecipeDetailActivity.this, "Ошибка связи с сервером", Toast.LENGTH_SHORT).show();
                            }
                        }));

        findViewById(R.id.btnAddToMenu).setOnClickListener(v -> openAddToMenuDialog());

        etTimerMinutes = findViewById(R.id.etTimerMinutes);
        tvTimerDisplay = findViewById(R.id.tvTimerDisplay);
        btnTimerStart = findViewById(R.id.btnTimerStart);
        etTimerMinutes.setText(String.valueOf(recipe.cookTimeMin));
        millisLeft = recipe.cookTimeMin * 60_000L;
        updateTimerText();

        btnTimerStart.setOnClickListener(v -> {
            if (timerRunning) pauseTimer();
            else startTimer();
        });
        findViewById(R.id.btnTimerReset).setOnClickListener(v -> resetTimer());
    }

    private void renderIngredients() {
        tvServings.setText(String.valueOf(servings));
        double factor = (double) servings / Math.max(1, recipe.baseServings);
        StringBuilder sb = new StringBuilder();
        if (recipe.ingredients != null) {
            for (RecipeIngredientDto ing : recipe.ingredients) {
                double q = ing.quantity * factor;
                sb.append("• ").append(ing.productName).append(" — ")
                        .append(DateUtils.formatQty(q)).append(" ").append(ing.unitLabel);
                if (ing.usedSubstitution != null) {
                    sb.append(" [есть замена: ").append(ing.usedSubstitution).append("]");
                } else if (ing.inFridge) {
                    sb.append(ing.isExpiring ? " [истекает!]" : " [есть дома]");
                } else {
                    sb.append(" [докупить]");
                }
                if (ing.substitutions != null && !ing.substitutions.isEmpty()) {
                    sb.append("\n   можно заменить на: ").append(String.join(", ", ing.substitutions));
                }
                sb.append("\n");
            }
        }
        tvIngredients.setText(sb.toString().trim());
    }

    private void openAddToMenuDialog() {
        String[] days = {"Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье"};
        Spinner spDay = new Spinner(this);
        spDay.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, days));

        new AlertDialog.Builder(this)
                .setTitle("Добавить в меню (" + servings + " порц.)")
                .setView(spDay)
                .setPositiveButton("Добавить", (d, w) -> {
                    int dayNum = spDay.getSelectedItemPosition() + 1;
                    ApiClient.getApi(this)
                            .addMenuEntry(session.getUserId(), new AddMenuEntryRequest(recipe.recipeId, dayNum, servings))
                            .enqueue(new Callback<MenuEntryDto>() {
                                @Override
                                public void onResponse(Call<MenuEntryDto> c, Response<MenuEntryDto> r) {
                                    Toast.makeText(RecipeDetailActivity.this, "Добавлено в меню!", Toast.LENGTH_SHORT).show();
                                }
                                @Override
                                public void onFailure(Call<MenuEntryDto> c, Throwable t) {
                                    Toast.makeText(RecipeDetailActivity.this, "Ошибка добавления", Toast.LENGTH_SHORT).show();
                                }
                            });
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void startTimer() {
        if (millisLeft <= 0) {
            int mins = 1;
            try { mins = Math.max(1, Integer.parseInt(etTimerMinutes.getText().toString().trim())); }
            catch (Exception ignored) {}
            millisLeft = mins * 60_000L;
        }
        timer = new CountDownTimer(millisLeft, 1000) {
            @Override
            public void onTick(long ms) {
                millisLeft = ms;
                updateTimerText();
            }

            @Override
            public void onFinish() {
                timerRunning = false;
                millisLeft = 0;
                updateTimerText();
                btnTimerStart.setText("Старт");
                playTimerSignal();
            }
        }.start();
        timerRunning = true;
        btnTimerStart.setText("Пауза");
    }

    private void pauseTimer() {
        if (timer != null) timer.cancel();
        timerRunning = false;
        btnTimerStart.setText("Старт");
    }

    private void resetTimer() {
        if (timer != null) timer.cancel();
        timerRunning = false;
        int mins = recipe.cookTimeMin;
        try { mins = Math.max(1, Integer.parseInt(etTimerMinutes.getText().toString().trim())); }
        catch (Exception ignored) {}
        millisLeft = mins * 60_000L;
        updateTimerText();
        btnTimerStart.setText("Старт");
    }

    private void updateTimerText() {
        long sec = millisLeft / 1000;
        tvTimerDisplay.setText(String.format(Locale.US, "%02d:%02d", sec / 60, sec % 60));
    }

    private void playTimerSignal() {
        try {
            Uri notif = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            Ringtone r = RingtoneManager.getRingtone(getApplicationContext(), notif);
            if (r != null) r.play();
            Vibrator vib = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (vib != null && vib.hasVibrator()) {
                vib.vibrate(VibrationEffect.createOneShot(800, VibrationEffect.DEFAULT_AMPLITUDE));
            }
        } catch (Exception ignored) {}

        new AlertDialog.Builder(this)
                .setTitle("Таймер сработал!")
                .setMessage("Время приготовления блюда «" + recipe.title + "» истекло.")
                .setPositiveButton("ОК", null)
                .show();
    }

    @Override
    protected void onDestroy() {
        if (timer != null) timer.cancel();
        super.onDestroy();
    }
}