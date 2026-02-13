package com.example.mqtt_temperature_plot;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;

import org.eclipse.paho.client.mqttv3.*;

import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {

    private static final String BROKER_URI = "tcp://test.mosquitto.org:1883";
    private static final String TOPIC = "sensor/temperature";

    TextView tempText;
    LineChart lineChart;

    ArrayList<Entry> entries = new ArrayList<>();
    int timeIndex = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tempText = findViewById(R.id.tempText);
        lineChart = findViewById(R.id.lineChart);

        setupChart();
        tempText.setText("Waiting for MQTT...");

        // ✅ Start MQTT safely in background
        startMQTT();
    }

    private void setupChart() {
        LineDataSet dataSet = new LineDataSet(entries, "Temperature (°C)");
        dataSet.setLineWidth(2f);
        dataSet.setCircleRadius(3f);
        lineChart.setData(new LineData(dataSet));
        lineChart.getDescription().setEnabled(false);
        lineChart.invalidate();
    }

    private void startMQTT() {
        new Thread(() -> {
            try {
                String clientId = MqttClient.generateClientId();
                MqttClient client = new MqttClient(BROKER_URI, clientId, null);

                MqttConnectOptions options = new MqttConnectOptions();
                options.setCleanSession(true);

                client.connect(options);
                client.subscribe(TOPIC);

                client.setCallback(new MqttCallback() {
                    @Override
                    public void connectionLost(Throwable cause) {}

                    @Override
                    public void messageArrived(String topic, MqttMessage message) {
                        runOnUiThread(() -> updateUI(message.toString()));
                    }

                    @Override
                    public void deliveryComplete(IMqttDeliveryToken token) {}
                });

            } catch (Exception e) {
                runOnUiThread(() ->
                        tempText.setText("MQTT not connected")
                );
            }
        }).start();
    }

    private void updateUI(String payload) {
        try {
            float temperature = Float.parseFloat(payload);
            tempText.setText("Temperature: " + temperature + " °C");

            entries.add(new Entry(timeIndex++, temperature));
            lineChart.setData(new LineData(
                    new LineDataSet(entries, "Temperature (°C)")
            ));
            lineChart.invalidate();

        } catch (Exception ignored) {}
    }
}
