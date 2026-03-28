package com.clipping.model.entity;

import com.clipping.infrastructure.persistence.converter.StringArrayJsonConverter;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "bgm_track")
@EntityListeners(AuditingEntityListener.class)
public class BgmTrack {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    private String artist;

    @Column(nullable = false)
    private String filePath;

    private Long durationMs;

    private String genre;

    private String mood;

    private Integer tempoBpm;

    private Boolean isRoyaltyFree;

    @Convert(converter = StringArrayJsonConverter.class)
    @Column(columnDefinition = "json")
    private String[] tags;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
