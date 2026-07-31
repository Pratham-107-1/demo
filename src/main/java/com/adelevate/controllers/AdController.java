package com.adelevate.controllers;

import com.adelevate.dtos.ads.AdRequestDto;
import com.adelevate.dtos.ads.AdResponseDto;
import com.adelevate.enums.AdStatus;
import com.adelevate.services.AdService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ads")
@RequiredArgsConstructor
public class AdController {

    private final AdService adService;

    // ✅ Create new Ad
    @PostMapping
    public ResponseEntity<AdResponseDto> createAd(@RequestBody AdRequestDto dto) {
        return ResponseEntity.ok(adService.createAd(dto));
    }

    // ✅ Get Ad by ID
    @GetMapping("/{id}")
    public ResponseEntity<AdResponseDto> getAdById(@PathVariable Long id) {
        return ResponseEntity.ok(adService.getAdById(id));
    }

    // ✅ Get all Ads, optionally filtered by status (e.g. GET /api/ads?status=APPROVED)
    @GetMapping
    public ResponseEntity<List<AdResponseDto>> getAllAds(
            @RequestParam(required = false) String status) {
        if (status != null && !status.isBlank()) {
            try {
                return ResponseEntity.ok(adService.getAdsByStatus(AdStatus.valueOf(status)));
            } catch (IllegalArgumentException e) {
                return ResponseEntity.badRequest().build();
            }
        }
        return ResponseEntity.ok(adService.getAllAds());
    }

    // ✅ Update Ad
    @PutMapping("/{id}")
    public ResponseEntity<AdResponseDto> updateAd(@PathVariable Long id, @RequestBody AdRequestDto dto) {
        return ResponseEntity.ok(adService.updateAd(id, dto));
    }

    // ✅ Delete Ad
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAd(@PathVariable Long id) {
        adService.deleteAd(id);
        return ResponseEntity.noContent().build();
    }

    // ✅ Approve Ad
    @PutMapping("/{id}/approve")
    public ResponseEntity<AdResponseDto> approveAd(@PathVariable Long id) {
        return ResponseEntity.ok(adService.approveAd(id));
    }

    // ✅ Reject Ad
    @PutMapping("/{id}/reject")
    public ResponseEntity<AdResponseDto> rejectAd(@PathVariable Long id) {
        return ResponseEntity.ok(adService.rejectAd(id));
    }

    // ✅ Get Approved Ads
    @GetMapping("/approved")
    public ResponseEntity<List<AdResponseDto>> getApprovedAds() {
        return ResponseEntity.ok(adService.getApprovedAds());
    }

    // ✅ Get Active Ads
    @GetMapping("/active")
    public ResponseEntity<List<AdResponseDto>> getActiveAds() {
        return ResponseEntity.ok(adService.getActiveAds());
    }

    // ✅ Update Ad Status (used by Payment microservice only — never for
    // approval decisions, which must go through the admin-guarded
    // /{id}/approve and /{id}/reject endpoints instead)
    private static final java.util.Set<AdStatus> PAYMENT_LIFECYCLE_STATUSES = java.util.Set.of(
            AdStatus.PENDING_PAYMENT,
            AdStatus.PENDING_APPROVAL,
            AdStatus.PAYMENT_FAILED
    );

    @PutMapping("/{adId}/status")
    public ResponseEntity<String> updateAdStatus(@PathVariable Long adId,
                                                 @RequestParam String status) {
        try {
            AdStatus adStatus = AdStatus.valueOf(status);

            if (!PAYMENT_LIFECYCLE_STATUSES.contains(adStatus)) {
                return ResponseEntity.status(403).body(
                        "Status '" + status + "' cannot be set via this endpoint. " +
                        "Use /api/ads/" + adId + "/approve or /reject instead.");
            }

            adService.updateAdStatusAfterPayment(adId, adStatus);
            return ResponseEntity.ok("Ad status updated to " + status);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body("Invalid status: " + status);
        }
    }
}
