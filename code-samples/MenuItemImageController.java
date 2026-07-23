package com.example.PayAtCounter_API.controller;

import com.example.PayAtCounter_API.dto.MenuItemImageDTO;
import com.example.PayAtCounter_API.service.MenuItemImageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/vendors/{vendorId}/stores/{storeId}/menu-items/{menuItemId}/images")
@RequiredArgsConstructor
public class MenuItemImageController {

    private final MenuItemImageService menuItemImageService;

    /**
     * US1: List all Menu Item Images with Vendor Id, Store Id, and Menu Item Id
     * GET /api/vendors/{vendorId}/stores/{storeId}/menu-items/{menuItemId}/images
     */
    @GetMapping
    public ResponseEntity<List<MenuItemImageDTO>> getAllMenuItemImages(
            @PathVariable String vendorId,
            @PathVariable String storeId,
            @PathVariable String menuItemId) {

        List<MenuItemImageDTO> images = menuItemImageService.getAllMenuItemImages(
                vendorId, storeId, menuItemId);

        return ResponseEntity.ok(images);
    }

    /**
     * US2: Upload a Menu Item Image with Vendor Id, Store Id, and Menu Item Id
     * POST /api/vendors/{vendorId}/stores/{storeId}/menu-items/{menuItemId}/images
     * Main Image should have isPrimary=true, rest should be false
     */
    @PostMapping
    public ResponseEntity<MenuItemImageDTO> uploadMenuItemImage(
            @PathVariable String vendorId,
            @PathVariable String storeId,
            @PathVariable String menuItemId,
            @RequestParam("image") MultipartFile imageFile,
            @RequestParam(value = "isPrimary", required = false, defaultValue = "false") Boolean isPrimary) {

        MenuItemImageDTO uploadedImage = menuItemImageService.uploadMenuItemImage(
                vendorId, storeId, menuItemId, imageFile, isPrimary);

        return ResponseEntity.status(HttpStatus.CREATED).body(uploadedImage);
    }

    /**
     * US3: Update image_url field with Vendor Id, Store Id, Menu Item Id, and Image Id
     * PUT /api/vendors/{vendorId}/stores/{storeId}/menu-items/{menuItemId}/images/{imageId}
     * Main Image should have isPrimary=true, rest should be false
     */
    @PutMapping("/{imageId}")
    public ResponseEntity<MenuItemImageDTO> updateMenuItemImage(
            @PathVariable String vendorId,
            @PathVariable String storeId,
            @PathVariable String menuItemId,
            @PathVariable String imageId,
            @RequestParam(value = "image", required = false) MultipartFile imageFile,
            @RequestParam(value = "isPrimary", required = false) Boolean isPrimary) {

        MenuItemImageDTO updatedImage = menuItemImageService.updateMenuItemImage(
                vendorId, storeId, menuItemId, imageId, imageFile, isPrimary);

        return ResponseEntity.ok(updatedImage);
    }
}