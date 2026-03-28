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
@Table(name = "output_video")
@EntityListeners(AuditingEntityListener.class)
public class OutputVideo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long projectId;

    private String platform;

    @Column(nullable = false)
    private String filePath;

    private Long fileSize;

    private Long durationMs;

    private Integer width;

    private Integer height;

    private String format;

    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Convert(converter = StringArrayJsonConverter.class)
    @Column(columnDefinition = "json")
    private String[] tags;

    private String coverPath;

    private String subtitlePath;

    private Long bgmId;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
