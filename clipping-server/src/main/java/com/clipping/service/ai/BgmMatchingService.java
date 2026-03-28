package com.clipping.service.ai;

import com.clipping.client.OpenAiClient;
import com.clipping.model.entity.BgmTrack;
import com.clipping.model.entity.SourceVideo;
import com.clipping.repository.BgmTrackRepository;
import com.clipping.repository.SourceVideoRepository;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

/**
 * Suggests background music tracks that match the emotional tone of a project's content.
 *
 * <p>Pipeline:
 * <ol>
 *   <li>Aggregate the project's video transcripts.</li>
 *   <li>Ask GPT-4o to identify the dominant mood and genre keywords.</li>
 *   <li>Query the {@link BgmTrackRepository} by mood and/or genre.</li>
 *   <li>Fall back to all available royalty-free tracks if the GPT response yields no results.</li>
 * </ol>
 *
 * <p>If OpenAI is not configured, falls back directly to the database query using generic mood.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BgmMatchingService {

    private static final String MOOD_SYSTEM_PROMPT = """
            You are a music supervisor. Analyze the provided video transcript and identify the best matching background music mood and genre.
            Return ONLY a valid JSON object with NO additional text, in this exact format:
            {"mood": "energetic", "genre": "electronic"}
            Mood options: happy, sad, energetic, calm, romantic, tense, inspirational, funny, dramatic
            Genre options: pop, electronic, classical, jazz, rock, folk, ambient, hip-hop, cinematic
            """;

    private final OpenAiClient openAiClient;
    private final SourceVideoRepository sourceVideoRepository;
    private final BgmTrackRepository bgmTrackRepository;

    /**
     * Suggests up to 5 BGM tracks matching the project's emotional tone.
     *
     * @param projectId the project ID
     * @return list of matching BGM tracks (may be empty if library is empty)
     */
    public List<BgmTrack> suggestBgm(Long projectId) {
        log.info("BgmMatchingService: suggesting BGM for project {}", projectId);

        String transcript = aggregateTranscript(projectId);

        String mood = null;
        String genre = null;

        if (openAiClient.isConfigured() && !transcript.isBlank()) {
            try {
                String response = openAiClient.chatComplete(MOOD_SYSTEM_PROMPT,
                        "Transcript:\n" + transcript);
                String json = response.trim()
                        .replaceFirst("^```(?:json)?\\s*", "")
                        .replaceFirst("\\s*```$", "");
                JsonObject obj = JsonParser.parseString(json).getAsJsonObject();
                mood = obj.has("mood") ? obj.get("mood").getAsString() : null;
                genre = obj.has("genre") ? obj.get("genre").getAsString() : null;
                log.info("BgmMatchingService: GPT suggested mood='{}', genre='{}'", mood, genre);
            } catch (IOException e) {
                log.warn("BgmMatchingService: GPT mood analysis failed, falling back to DB query", e);
            }
        } else {
            log.info("BgmMatchingService: OpenAI not configured, querying by mood/genre directly");
        }

        List<BgmTrack> tracks = queryTracks(mood, genre);

        if (tracks.isEmpty()) {
            log.info("BgmMatchingService: no matching tracks found, returning all royalty-free tracks");
            tracks = bgmTrackRepository.findAll().stream()
                    .filter(t -> Boolean.TRUE.equals(t.getIsRoyaltyFree()))
                    .limit(5)
                    .toList();
        }

        log.info("BgmMatchingService: returning {} BGM suggestions for project {}", tracks.size(), projectId);
        return tracks.stream().limit(5).toList();
    }

    private List<BgmTrack> queryTracks(String mood, String genre) {
        if (mood != null && genre != null) {
            List<BgmTrack> tracks = bgmTrackRepository.findByMoodAndGenre(mood, genre);
            if (!tracks.isEmpty()) return tracks;
        }
        if (mood != null) {
            List<BgmTrack> tracks = bgmTrackRepository.findByMood(mood);
            if (!tracks.isEmpty()) return tracks;
        }
        if (genre != null) {
            List<BgmTrack> tracks = bgmTrackRepository.findByGenre(genre);
            if (!tracks.isEmpty()) return tracks;
        }
        return Collections.emptyList();
    }

    private String aggregateTranscript(Long projectId) {
        List<SourceVideo> videos = sourceVideoRepository.findByProjectId(projectId);
        StringBuilder sb = new StringBuilder();
        for (SourceVideo v : videos) {
            if (v.getTranscript() != null && !v.getTranscript().isBlank()) {
                sb.append(v.getTranscript()).append("\n");
            }
        }
        return sb.toString().trim();
    }
}
