package com.clipping.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;
import com.openai.models.audio.AudioResponseFormat;
import com.openai.models.audio.transcriptions.TranscriptionCreateParams;
import com.openai.models.audio.transcriptions.TranscriptionCreateResponse;
import com.openai.models.audio.transcriptions.TranscriptionSegment;
import com.openai.models.audio.transcriptions.TranscriptionVerbose;
import com.openai.models.chat.completions.ChatCompletion;
import com.openai.models.chat.completions.ChatCompletionCreateParams;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;

/**
 * OpenAI client backed entirely by the official com.openai:openai-java SDK.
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

    private OpenAIClient sdkClient;


    @PostConstruct
    void init() {
        if (isConfigured()) {
            sdkClient = OpenAIOkHttpClient.builder()
                    .apiKey(apiKey)
                    .baseUrl(baseUrl)
                    .build();
            log.info("[OpenAI] SDK 初始化完成: baseUrl={}, model={}, whisperModel={}",
                    baseUrl, model, whisperModel);
        } else {
            log.warn("[OpenAI] API key 未配置，AI 功能不可用");
        }
    }

    /**
     * Sends a chat completion request via the official SDK.
     */
    public String chatComplete(String systemPrompt, String userContent) throws IOException {
        requireApiKey();

        log.info("[OpenAI] GPT 请求: model={}, systemPrompt={} chars, userContent={} chars",
                model, systemPrompt.length(), userContent.length());
        long start = System.currentTimeMillis();

        ChatCompletionCreateParams params = ChatCompletionCreateParams.builder()
                .model(model)
                .addSystemMessage(systemPrompt)
                .addUserMessage(userContent)
                .temperature(0.7)
                .build();

        try {
            ChatCompletion completion = sdkClient.chat().completions().create(params);
            long elapsed = System.currentTimeMillis() - start;
            String content = completion.choices().get(0).message().content().orElse("");

            completion.usage().ifPresentOrElse(
                    usage -> log.info("[OpenAI] GPT 响应成功: 耗时={} ms, 回复={} chars, tokens(prompt={}, completion={}, total={})",
                            elapsed, content.length(),
                            usage.promptTokens(), usage.completionTokens(), usage.totalTokens()),
                    () -> log.info("[OpenAI] GPT 响应成功: 耗时={} ms, 回复={} chars", elapsed, content.length())
            );

            return content;
        } catch (Exception e) {
            long elapsed = System.currentTimeMillis() - start;
            log.error("[OpenAI] GPT 请求失败: 耗时={} ms, error={}", elapsed, e.getMessage(), e);
            throw new IOException("GPT API error: " + e.getMessage(), e);
        }
    }

    /**
     * Transcribes an audio file via Whisper using the official SDK.
     * Returns a verbose_json-compatible JSON string with {@code text} and {@code segments},
     * matching what {@link com.clipping.service.ai.TranscriptionService} expects.
     */
    public String transcribeAudio(File audioFile) throws IOException {
        requireApiKey();

        log.info("[OpenAI] Whisper 请求: file={}, size={} KB, model={}, language={}",
                audioFile.getName(), audioFile.length() / 1024, whisperModel, whisperLanguage);
        long start = System.currentTimeMillis();

        TranscriptionCreateParams params = TranscriptionCreateParams.builder()
                .file(audioFile.toPath())
                .model(whisperModel)
                .language(whisperLanguage)
                .responseFormat(AudioResponseFormat.VERBOSE_JSON)
                .build();

        try {
            TranscriptionCreateResponse response = sdkClient.audio().transcriptions().create(params);
            TranscriptionVerbose transcription = response.asVerbose();
            long elapsed = System.currentTimeMillis() - start;

            // Reconstruct JSON compatible with TranscriptionService parser
            JsonObject json = new JsonObject();
            json.addProperty("text", transcription.text());

            JsonArray segmentsArray = new JsonArray();
            transcription.segments().ifPresent(segs -> {
                for (TranscriptionSegment seg : segs) {
                    JsonObject s = new JsonObject();
                    s.addProperty("start", seg.start());
                    s.addProperty("end", seg.end());
                    s.addProperty("text", seg.text());
                    segmentsArray.add(s);
                }
            });
            json.add("segments", segmentsArray);

            log.info("[OpenAI] Whisper 响应成功: 耗时={} ms, 转录={} chars, segments={}",
                    elapsed, transcription.text().length(), segmentsArray.size());

            return json.toString();
        } catch (Exception e) {
            long elapsed = System.currentTimeMillis() - start;
            log.error("[OpenAI] Whisper 请求失败: 耗时={} ms, error={}", elapsed, e.getMessage(), e);
            throw new IOException("Whisper API error: " + e.getMessage(), e);
        }
    }

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }

    private void requireApiKey() {
        if (!isConfigured()) {
            throw new IllegalStateException("OPENAI_API_KEY is not configured. Set clipping.ai.openai.api-key.");
        }
    }
}
