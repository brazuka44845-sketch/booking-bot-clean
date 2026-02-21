package org.example;

import okhttp3.*;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.Properties;

public class GroqService {
    private static final String API_URL = "https://api.groq.com/openai/v1/chat/completions";
    private final String apiKey;
    private final OkHttpClient client;

    public GroqService(Properties props) {
        this.apiKey = props.getProperty("groq.api.key");
        this.client = new OkHttpClient();
    }

    public String getAIResponse(String userMessage) {
        try {
            JSONObject json = new JSONObject();
            json.put("model", "llama-3.1-8b-instant");
            json.put("messages", new JSONArray()
                    .put(new JSONObject()
                            .put("role", "system")
                            .put("content", "Ты помощник бота бронирования спортивных тренировок. Помогай клиентам записаться на тренировки, выбирать время, отвечать на вопросы. Будь дружелюбным и кратким. Если клиент хочет записаться, уточни детали: вид спорта, дату и время."))
                    .put(new JSONObject()
                            .put("role", "user")
                            .put("content", userMessage))
            );

            RequestBody body = RequestBody.create(
                    json.toString(),
                    MediaType.parse("application/json")
            );

            Request request = new Request.Builder()
                    .url(API_URL)
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .post(body)
                    .build();

            try (Response response = client.newCall(request).execute()) {
                if (!response.isSuccessful()) {
                    return "Извини, произошла ошибка. Попробуй позже.";
                }

                String responseBody = response.body().string();
                JSONObject jsonResponse = new JSONObject(responseBody);
                return jsonResponse
                        .getJSONArray("choices")
                        .getJSONObject(0)
                        .getJSONObject("message")
                        .getString("content");
            }
        } catch (IOException e) {
            e.printStackTrace();
            return "Извини, я не могу сейчас ответить. Попробуй позже.";
        }
    }
}