package com.clipping.client;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.util.concurrent.TimeUnit;

/**
 * HTTP client for OpenAI APIs (Whisper transcription and GPT chat completion).
 * Requires OPENAI_API_KEY environment variable to be set.
 */
@Slf4j
@Component
public class OpenAiClient {

    @Value("${clipping.ai.openai.api-key:}")
    private String apiKey;

    @Value("${clipping.ai.openai.base-url:https://api.openai.com/v1}")
    private String baseUrl;

    @Value("${clipping.ai.openai.model:gpt-4o}")
    private String model;

    @Value("${clipping.ai.whisper.model:whisper-1}")
    private String whisperModel;

    @Value("${clipping.ai.whisper.language:zh}")
    private String whisperLanguage;

    private final OkHttpClient httpClient = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(300, TimeUnit.SECONDS)
            .writeTimeout(300, TimeUnit.SECONDS)
            .build();

    private final Gson gson = new Gson();

    /**
     * Transcribes an audio/video file via Whisper API.
     * Returns the raw verbose_json response body (includes text + segments with timestamps).
     *
     * @param audioFile local audio/video file to transcribe
     * @return raw JSON string from Whisper API
     * @throws IOException          on HTTP error
     * @throws IllegalStateException if API key is not configured
     */
    public String transcribeAudio(File audioFile) throws IOException {
        requireApiKey();

        RequestBody requestBody = new MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("file", audioFile.getName(),
                        RequestBody.create(audioFile, MediaType.parse("audio/mpeg")))
                .addFormDataPart("model", whisperModel)
                .addFormDataPart("language", whisperLanguage)
                .addFormDataPart("response_format", "verbose_json")
                .build();

        Request request = new Request.Builder()
                .url(baseUrl + "/audio/transcriptions")
                .header("Authorization", "Bearer " + apiKey)
                .post(requestBody)
                .build();

        log.info("Calling Whisper API for file: {}", audioFile.getName());
        try (Response response = httpClient.newCall(request).execute()) {
            String body = response.body() != null ? response.body().string() : "";
            if (!response.isSuccessful()) {
                throw new IOException("Whisper API error " + response.code() + ": " + body);
            }
            return body;
        }
    }

    /**
     * Sends a chat completion request to the configured GPT model.
     *
     * @param systemPrompt the system message defining GPT's role/instructions
     * @param userContent  the user message (e.g. transcript or analysis request)
     * @return the assistant's reply content string
     * @throws IOException          on HTTP error
     * @throws IllegalStateException if API key is not configured
     */
    public String chatComplete(String systemPrompt, String userContent) throws IOException {
        requireApiKey();

        JsonObject body = new JsonObject();
        body.addProperty("model", model);
        body.addProperty("temperature", 0.7);

        JsonArray messages = new JsonArray();
        JsonObject systemMsg = new JsonObject();
        systemMsg.addProperty("role", "system");
        systemMsg.addProperty("content", systemPrompt);
        messages.add(systemMsg);

        JsonObject userMsg = new JsonObject();
        userMsg.addProperty("role", "user");
        userMsg.addProperty("content", userContent);
        messages.add(userMsg);

        body.add("messages", messages);

        String jsonBody = gson.toJson(body);

        Request request = new Request.Builder()
                .url(baseUrl + "/chat/completions")
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .post(RequestBody.create(jsonBody, MediaType.parse("application/json")))
                .build();

        log.info("Calling GPT API, model={}, prompt_length={}", model, userContent.length());
        try (Response response = httpClient.newCall(request).execute()) {
            String responseBody = response.body() != null ? response.body().string() : "";
            if (!response.isSuccessful()) {
                throw new IOException("GPT API error " + response.code() + ": " + responseBody);
            }
            JsonObject json = JsonParser.parseString(responseBody).getAsJsonObject();
            return json.getAsJsonArray("choices")
                    .get(0).getAsJsonObject()
                    .getAsJsonObject("message")
                    .get("content").getAsString();
        }
    }

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }

    private void requireApiKey() {
        if (!isConfigured()) {
            throw new IllegalStateException("OPENAI_API_KEY is not configured. Set the OPENAI_API_KEY environment variable.");
        }
    }
}
