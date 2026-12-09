package com.eatit.app.ui;


import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.eatit.app.R;
import com.eatit.app.model.Models.*;
import com.eatit.app.network.ApiClient;
import com.eatit.app.storage.SessionManager;
import com.google.android.material.textfield.TextInputEditText;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends AppCompatActivity {

    private TextInputEditText etUser, etPass, etUrl;
    private SessionManager session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        session = new SessionManager(this);

        if (session.getUserId() != null) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_login);
        etUser = findViewById(R.id.etUsername);
        etPass = findViewById(R.id.etPassword);
        etUrl = findViewById(R.id.etServerUrl);
        Button btnLogin = findViewById(R.id.btnLogin);
        Button btnDemoUser = findViewById(R.id.btnDemoUser);
        Button btnDemoAdmin = findViewById(R.id.btnDemoAdmin);

        etUrl.setText(session.getBaseUrl());

        btnDemoUser.setOnClickListener(v -> {
            etUser.setText("user");
            etPass.setText("1234");
            doLogin();
        });

        btnDemoAdmin.setOnClickListener(v -> {
            etUser.setText("admin");
            etPass.setText("admin");
            doLogin();
        });

        btnLogin.setOnClickListener(v -> doLogin());
    }

    private void doLogin() {
        String u = etUser.getText() != null ? etUser.getText().toString().trim() : "";
        String p = etPass.getText() != null ? etPass.getText().toString().trim() : "";
        String url = etUrl.getText() != null ? etUrl.getText().toString().trim() : "";

        if (u.isEmpty() || p.isEmpty()) {
            Toast.makeText(this, "Введите логин и пароль", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!url.isEmpty()) {
            session.setBaseUrl(url);
            ApiClient.reset();
        }

        ApiClient.getApi(this).login(new LoginRequest(u, p)).enqueue(new Callback<LoginResponse>() {
            @Override
            public void onResponse(Call<LoginResponse> call, Response<LoginResponse> res) {
                if (res.isSuccessful() && res.body() != null) {
                    LoginResponse body = res.body();
                    session.saveUser(body.userId, body.username, body.role, body.expiringThresholdDays);
                    startActivity(new Intent(LoginActivity.this, MainActivity.class));
                    finish();
                } else {
                    Toast.makeText(LoginActivity.this, "Неверный логин или пароль", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<LoginResponse> call, Throwable t) {
                Toast.makeText(LoginActivity.this,
                        "Не удалось подключиться к серверу. Проверьте подключение и что сервер запущен.",
                        Toast.LENGTH_LONG).show();
            }
        });
    }
}