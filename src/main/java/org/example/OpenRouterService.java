package org.example;

import okhttp3.*;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.Properties;

public class OpenRouterService {
    private static final String API_URL = "https://api.groq.com/openai/v1/chat/completions";
    private final String apiKey;
    private final OkHttpClient client;

    public OpenRouterService(Properties props) {
        this.apiKey = props.getProperty("groq.api.key");
        this.client = new OkHttpClient();
    }

    public String getAIResponse(String userMessage) {
        try {
            System.out.println("Отправляю запрос к Groq...");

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

            System.out.println("Запрос создан, отправляю...");

            try (Response response = client.newCall(request).execute()) {
                System.out.println("Получен ответ: HTTP " + response.code());

                String responseBody = response.body().string();
                System.out.println("Тело ответа: " + responseBody);

                if (!response.isSuccessful()) {
                    System.err.println("ОШИБКА HTTP: " + response.code());
                    return "Извини, произошла ошибка. Попробуй позже.";
                }

                JSONObject jsonResponse = new JSONObject(responseBody);
                return jsonResponse
                        .getJSONArray("choices")
                        .getJSONObject(0)
                        .getJSONObject("message")
                        .getString("content");
            }
        } catch (IOException e) {
            System.err.println("ОШИБКА IO: " + e.getMessage());
            e.printStackTrace();
            return "Извини, я не могу сейчас ответить. Попробуй позже.";
        } catch (Exception e) {
            System.err.println("ОШИБКА: " + e.getMessage());
            e.printStackTrace();
            return "Извини, произошла ошибка. Попробуй позже.";
        }
    }
}