package com.healthtracker.api.model;

import com.healthtracker.wellness.api.Wellness.Sync;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "wearable_sync_logs")
@NoArgsConstructor
public class WearableSync {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long userId;
    private Instant syncedAt;
    private String format;
    private int imported;
    private int skipped;

    public WearableSync(long userId, Sync sync) {
        this.userId = userId;
        syncedAt = sync.at();
        format = sync.format();
        imported = sync.imported();
        skipped = sync.skipped();
    }

    public Sync toSync() {
        return new Sync(syncedAt, format, imported, skipped);
    }
}
