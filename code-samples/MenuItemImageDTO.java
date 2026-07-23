package com.example.PayAtCounter_API.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class MenuItemImageDTO {
    private String imageId;
    private String menuItemId;
    private String storeId;
    private String vendorId;
    private String imageUrl;
    private Boolean isPrimary;
    private Instant uploadedAt;
}