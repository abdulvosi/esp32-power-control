package com.example.esp32control;


import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.switchmaterial.SwitchMaterial;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class MainActivity extends AppCompatActivity {

    private EditText etIp;
    private Button btnConnect, btnMinus, btnPlus;
    private SwitchMaterial swPower;
    private SeekBar seekLevel;
    private TextView tvLevel;

    private boolean updatingUi = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etIp = findViewById(R.id.etIp);
        btnConnect = findViewById(R.id.btnConnect);
        swPower = findViewById(R.id.swPower);
        seekLevel = findViewById(R.id.seekLevel);
        tvLevel = findViewById(R.id.tvLevel);
        btnMinus = findViewById(R.id.btnMinus);
        btnPlus = findViewById(R.id.btnPlus);

        btnConnect.setOnClickListener(v -> sendRequest("/status"));

        swPower.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (!updatingUi) {
                sendRequest(isChecked ? "/on" : "/off");
            }
        });

        seekLevel.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                tvLevel.setText("Мощность: " + progress + "%");
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                if (!updatingUi) {
                    sendRequest("/level?value=" + seekBar.getProgress());
                }
            }
        });

        btnMinus.setOnClickListener(v -> changeLevel(-10));
        btnPlus.setOnClickListener(v -> changeLevel(10));
    }

    private void changeLevel(int delta) {
        int newLevel = Math.max(0, Math.min(100, seekLevel.getProgress() + delta));
        seekLevel.setProgress(newLevel);
        sendRequest("/level?value=" + newLevel);
    }

    private void sendRequest(String path) {
        String ip = etIp.getText().toString().trim();
        if (ip.isEmpty()) {
            Toast.makeText(this, "Введите IP адрес ESP32", Toast.LENGTH_SHORT).show();
            return;
        }

        new Thread(() -> {
            try {
                URL url = new URL("http://" + ip + path);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(3000);
                conn.setReadTimeout(3000);

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
                reader.close();
                conn.disconnect();

                JSONObject json = new JSONObject(sb.toString());
                boolean on = json.getBoolean("on");
                int level = json.getInt("level");
                runOnUiThread(() -> updateUi(on, level));
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this,
                        "Ошибка связи: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    private void updateUi(boolean on, int level) {
        updatingUi = true;
        swPower.setChecked(on);
        seekLevel.setProgress(level);
        tvLevel.setText("Мощность: " + level + "%");
        updatingUi = false;
    }
}