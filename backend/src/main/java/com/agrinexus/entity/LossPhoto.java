package com.agrinexus.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "loss_photos")
public class LossPhoto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "loss_report_id", nullable = false)
    private LossReport lossReport;

    @Column(name = "original_filename", nullable = false, length = 255)
    private String originalFilename;

    @Column(name = "content_type", nullable = false, length = 80)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private Long sizeBytes;

    @Column(name = "client_sha256", nullable = false, length = 64)
    private String clientSha256;

    @Column(name = "server_sha256", nullable = false, length = 64)
    private String serverSha256;

    private Double latitude;
    private Double longitude;

    @Column(name = "captured_at_ist", length = 64)
    private String capturedAtIst;

    @Lob
    @Column(name = "image_bytes", nullable = false, columnDefinition = "LONGBLOB")
    private byte[] imageBytes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public LossReport getLossReport() { return lossReport; }
    public void setLossReport(LossReport lossReport) { this.lossReport = lossReport; }
    public String getOriginalFilename() { return originalFilename; }
    public void setOriginalFilename(String originalFilename) { this.originalFilename = originalFilename; }
    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }
    public Long getSizeBytes() { return sizeBytes; }
    public void setSizeBytes(Long sizeBytes) { this.sizeBytes = sizeBytes; }
    public String getClientSha256() { return clientSha256; }
    public void setClientSha256(String clientSha256) { this.clientSha256 = clientSha256; }
    public String getServerSha256() { return serverSha256; }
    public void setServerSha256(String serverSha256) { this.serverSha256 = serverSha256; }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
    public String getCapturedAtIst() { return capturedAtIst; }
    public void setCapturedAtIst(String capturedAtIst) { this.capturedAtIst = capturedAtIst; }
    public byte[] getImageBytes() { return imageBytes; }
    public void setImageBytes(byte[] imageBytes) { this.imageBytes = imageBytes; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
