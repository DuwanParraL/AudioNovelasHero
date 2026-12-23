package com.audionovelashero.api.media.repository;

import com.audionovelashero.api.media.domain.MediaAsset;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MediaAssetRepository extends JpaRepository<MediaAsset, UUID> {

    Optional<MediaAsset> findByObjectKey(String objectKey);
}
