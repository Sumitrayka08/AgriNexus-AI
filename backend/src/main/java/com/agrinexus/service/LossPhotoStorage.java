package com.agrinexus.service;

import com.agrinexus.entity.LossPhoto;
import com.agrinexus.entity.LossReport;

import java.util.Optional;

public interface LossPhotoStorage {

    LossPhoto saveVerifiedPhoto(
            LossReport report,
            String originalFilename,
            String declaredContentType,
            byte[] rawBytes,
            String clientSha256,
            Double latitude,
            Double longitude,
            String capturedAtIst
    );

    Optional<byte[]> loadPhotoBytes(Long photoId, Long ownerUserId);
}
