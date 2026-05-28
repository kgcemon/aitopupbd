package com.gamebazar.topup.utilities.request;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;

import java.io.IOException;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class    RequestHelper {

    private OkHttpClient client;
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    public RequestHelper() {
        client = new OkHttpClient();
    }

    // Callback interface
    public interface ApiCallback {
        void onSuccess(String response);
        void onFailure(String error);
    }

    // GET request
    public void get(String url, ApiCallback callback) {
        Request request = new Request.Builder()
                .url(url)
                .addHeader("Accept", "application/json")
                .addHeader("Content-Type", "application/json")
                .get()
                .build();

        client.newCall(request).enqueue(new Callback() {
            Handler mainHandler = new Handler(Looper.getMainLooper());

            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                mainHandler.post(() -> callback.onFailure(e.getMessage()));
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                String responseBody = response.body().string();
                mainHandler.post(() -> {
                    if (response.isSuccessful()) {
                        callback.onSuccess(responseBody);
                    } else {
                        callback.onFailure("Server Error: " + response.code());
                    }
                });
            }
        });
    }

    // POST request
    public void post(String url, String jsonBody, ApiCallback callback) {
        RequestBody body = RequestBody.create(jsonBody, JSON);

        Request request = new Request.Builder()
                .url(url)
                .addHeader("Accept", "application/json")
                .addHeader("Content-Type", "application/json")
                .post(body)
                .build();

        client.newCall(request).enqueue(new Callback() {
            Handler mainHandler = new Handler(Looper.getMainLooper());

            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                mainHandler.post(() -> callback.onFailure(e.getMessage()));
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                String responseBody = response.body().string();
                Handler mainHandler = new Handler(Looper.getMainLooper());

                mainHandler.post(() -> {
                    int statusCode = response.code(); // <-- This is the HTTP response code
                    Log.d("RESPONSE_CODE", String.valueOf(statusCode));

                    if (response.isSuccessful()) {
                        callback.onSuccess(responseBody); // HTTP 2xx
                    } else {
                        if (statusCode == 422){
                            callback.onFailure("নাম্বার দিতে হবে।");
                        } else {
                            callback.onFailure("Server Error: " + statusCode + " | " + responseBody); // HTTP 4xx/5xx
                        }
                    }
                });
            }


        });
    }
}
