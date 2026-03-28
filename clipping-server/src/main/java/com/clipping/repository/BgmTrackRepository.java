package com.clipping.repository;

import com.clipping.model.entity.BgmTrack;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BgmTrackRepository extends JpaRepository<BgmTrack, Long> {
    List<BgmTrack> findByMood(String mood);
    List<BgmTrack> findByGenre(String genre);
    List<BgmTrack> findByMoodAndGenre(String mood, String genre);
}
