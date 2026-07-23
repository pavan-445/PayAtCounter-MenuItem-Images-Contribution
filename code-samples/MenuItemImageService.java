package com.example.PayAtCounter_API.service;

import com.example.PayAtCounter_API.dto.MenuItemImageDTO;
import com.example.PayAtCounter_API.exception.ResourceNotFoundException;
import com.example.PayAtCounter_API.model.MenuItemImage;
import com.example.PayAtCounter_API.model.MenuItem;
import com.example.PayAtCounter_API.repository.MenuItemImageRepository;
import com.example.PayAtCounter_API.repository.StoreRepository;
import com.example.PayAtCounter_API.repository.VendorProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MenuItemImageService {

    private final MenuItemImageRepository menuItemImageRepository;
    private final StoreRepository storeRepository;
    private final VendorProfileRepository vendorProfileRepository;

    @Value("${file.upload-dir:uploads/menu-item-images}")
    private String uploadDir;

    /**
     * US1: List all Menu Item Images with Menu Item Id and Store Id
     */
    public List<MenuItemImageDTO> getAllMenuItemImages(String vendorId, String storeId, String menuItemId) {
        // Step 1: Validate Vendor ID exists
        if (!vendorProfileRepository.existsById(vendorId)) {
            throw new ResourceNotFoundException("Vendor not found with ID: " + vendorId);
        }

        // Step 2: Validate Store ID exists
        if (!storeRepository.existsById(storeId)) {
            throw new ResourceNotFoundException("Store not found with ID: " + storeId);
        }

        // Step 3: Validate that the Store belongs to the Vendor
        String actualVendorIdForStore = storeRepository.findById(storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Store not found with ID: " + storeId))
                .getVendor()
                .getVendorId();

        if (!actualVendorIdForStore.equals(vendorId)) {
            throw new ResourceNotFoundException(
                    "Store " + storeId + " does not belong to Vendor " + vendorId
            );
        }

        // Step 4: Fetch all images for the menu item
        List<MenuItemImage> images = menuItemImageRepository.findByMenuItemMenuItemId(menuItemId);

        // Step 5: Validate that images exist
        if (images.isEmpty()) {
            throw new ResourceNotFoundException(
                    "No images found for Menu Item ID: " + menuItemId
            );
        }

        // Step 6: Validate the menu item belongs to the correct store
        MenuItemImage firstImage = images.get(0);
        String actualStoreId = extractStoreId(firstImage);

        if (!actualStoreId.equals(storeId)) {
            throw new ResourceNotFoundException(
                    "Menu Item " + menuItemId + " does not belong to Store " + storeId
            );
        }

        // Step 7: Convert to DTO
        return images.stream()
                .map(image -> convertToDTO(image, storeId, vendorId))
                .collect(Collectors.toList());
    }

    /**
     * US2: Upload a Menu Item Image with Vendor Id, Store Id, and Menu Item Id
     * Main Image should have isPrimary=true, rest should be false
     */
    public MenuItemImageDTO uploadMenuItemImage(
            String vendorId,
            String storeId,
            String menuItemId,
            MultipartFile imageFile,
            Boolean isPrimary) {

        // Step 1: Validate Vendor ID exists
        if (!vendorProfileRepository.existsById(vendorId)) {
            throw new ResourceNotFoundException("Vendor not found with ID: " + vendorId);
        }

        // Step 2: Validate Store ID exists
        if (!storeRepository.existsById(storeId)) {
            throw new ResourceNotFoundException("Store not found with ID: " + storeId);
        }

        // Step 3: Validate that the Store belongs to the Vendor
        String actualVendorIdForStore = storeRepository.findById(storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Store not found with ID: " + storeId))
                .getVendor()
                .getVendorId();

        if (!actualVendorIdForStore.equals(vendorId)) {
            throw new ResourceNotFoundException(
                    "Store " + storeId + " does not belong to Vendor " + vendorId
            );
        }

        // Step 4: Validate image file
        if (imageFile == null || imageFile.isEmpty()) {
            throw new IllegalArgumentException("Image file cannot be empty");
        }

        // Validate file type (only images allowed)
        String contentType = imageFile.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new IllegalArgumentException("Only image files are allowed");
        }

        // Step 5: Fetch existing images for the menu item to validate and get MenuItem reference
        List<MenuItemImage> existingImages = menuItemImageRepository.findByMenuItemMenuItemId(menuItemId);

        MenuItem menuItem;

        if (existingImages.isEmpty()) {
            // No existing images - cannot validate MenuItem without MenuItemRepository
            throw new ResourceNotFoundException(
                    "Cannot upload first image for Menu Item ID: " + menuItemId +
                            ". Please ensure the menu item exists and has at least one image, " +
                            "or use a different approach to create the first image."
            );
        } else {
            // Images exist, validate
            MenuItemImage firstImage = existingImages.get(0);
            menuItem = firstImage.getMenuItem();

            // Step 6: Validate the menu item belongs to the correct store
            String actualStoreId = extractStoreId(firstImage);

            if (!actualStoreId.equals(storeId)) {
                throw new ResourceNotFoundException(
                        "Menu Item " + menuItemId + " does not belong to Store " + storeId
                );
            }

            // Step 7: If this image is set as primary, unset other primary images
            // Main Image should have isPrimary=true, rest should be false
            if (isPrimary != null && isPrimary) {
                existingImages.forEach(image -> {
                    if (image.getIsPrimary()) {
                        image.setIsPrimary(false);
                        menuItemImageRepository.save(image);
                    }
                });
            }
        }

        // Step 8: Upload the image file and get the URL
        String imageUrl;
        try {
            imageUrl = storeFile(imageFile, menuItemId);
        } catch (IOException e) {
            throw new RuntimeException("Failed to upload image: " + e.getMessage());
        }

        // Step 9: Create and save the MenuItemImage entity
        MenuItemImage menuItemImage = new MenuItemImage();
        menuItemImage.setMenuItem(menuItem);
        menuItemImage.setImageUrl(imageUrl);
        menuItemImage.setIsPrimary(isPrimary != null ? isPrimary : false);
        menuItemImage.setUploadedAt(Instant.now());

        MenuItemImage savedImage = menuItemImageRepository.save(menuItemImage);

        // Step 10: Return DTO
        return convertToDTO(savedImage, storeId, vendorId);
    }

    /**
     * US3: Update image_url field with Menu Item Id and Store Id
     * Main Image should have isPrimary=true, rest should be false
     */
    public MenuItemImageDTO updateMenuItemImage(
            String vendorId,
            String storeId,
            String menuItemId,
            String imageId,
            MultipartFile imageFile,
            Boolean isPrimary) {

        // Step 1: Validate Vendor ID exists
        if (!vendorProfileRepository.existsById(vendorId)) {
            throw new ResourceNotFoundException("Vendor not found with ID: " + vendorId);
        }

        // Step 2: Validate Store ID exists
        if (!storeRepository.existsById(storeId)) {
            throw new ResourceNotFoundException("Store not found with ID: " + storeId);
        }

        // Step 3: Validate that the Store belongs to the Vendor
        String actualVendorIdForStore = storeRepository.findById(storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Store not found with ID: " + storeId))
                .getVendor()
                .getVendorId();

        if (!actualVendorIdForStore.equals(vendorId)) {
            throw new ResourceNotFoundException(
                    "Store " + storeId + " does not belong to Vendor " + vendorId
            );
        }

        // Step 4: Find the existing image
        MenuItemImage existingImage = menuItemImageRepository.findById(imageId)
                .orElseThrow(() -> new ResourceNotFoundException("Image not found with ID: " + imageId));

        // Step 5: Validate that the image belongs to the menu item
        if (!existingImage.getMenuItem().getMenuItemId().equals(menuItemId)) {
            throw new ResourceNotFoundException(
                    "Image " + imageId + " does not belong to Menu Item " + menuItemId
            );
        }

        // Step 6: Validate that the menu item belongs to the correct store
        String actualStoreId = extractStoreId(existingImage);
        if (!actualStoreId.equals(storeId)) {
            throw new ResourceNotFoundException(
                    "Menu Item " + menuItemId + " does not belong to Store " + storeId
            );
        }

        // Step 7: If image file is provided, validate and upload new image
        if (imageFile != null && !imageFile.isEmpty()) {
            // Validate file type (only images allowed)
            String contentType = imageFile.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                throw new IllegalArgumentException("Only image files are allowed");
            }

            // Upload new image file and get the URL
            String newImageUrl;
            try {
                newImageUrl = storeFile(imageFile, menuItemId);
                existingImage.setImageUrl(newImageUrl);
            } catch (IOException e) {
                throw new RuntimeException("Failed to upload image: " + e.getMessage());
            }
        }

        // Step 8: If isPrimary is being set to true, unset other primary images
        // Main Image should have isPrimary=true, rest should be false
        if (isPrimary != null && isPrimary) {
            List<MenuItemImage> allImages = menuItemImageRepository.findByMenuItemMenuItemId(menuItemId);
            allImages.forEach(image -> {
                if (!image.getImageId().equals(imageId) && image.getIsPrimary()) {
                    image.setIsPrimary(false);
                    menuItemImageRepository.save(image);
                }
            });
            existingImage.setIsPrimary(true);
        } else if (isPrimary != null && !isPrimary) {
            existingImage.setIsPrimary(false);
        }

        // Step 9: Save and return the updated image
        MenuItemImage updatedImage = menuItemImageRepository.save(existingImage);

        return convertToDTO(updatedImage, storeId, vendorId);
    }

    // Helper method: Extract Store ID from MenuItemImage
    private String extractStoreId(MenuItemImage image) {
        try {
            // Navigate: MenuItemImage → MenuItem → MenuSubcategory → MenuCategory → Store
            return image.getMenuItem()
                    .getSubcategory()
                    .getCategory()
                    .getStore()
                    .getStoreId();
        } catch (Exception e) {
            throw new ResourceNotFoundException("Unable to extract Store ID from Menu Item");
        }
    }

    // Helper method: Convert MenuItemImage entity to MenuItemImageDTO
    private MenuItemImageDTO convertToDTO(MenuItemImage image, String storeId, String vendorId) {
        return new MenuItemImageDTO(
                image.getImageId(),
                image.getMenuItem().getMenuItemId(),
                storeId,
                vendorId,
                image.getImageUrl(),
                image.getIsPrimary(),
                image.getUploadedAt()
        );
    }

    // Helper method: Store file in filesystem
    private String storeFile(MultipartFile file, String menuItemId) throws IOException {
        // Initialize file storage location
        Path fileStorageLocation = Paths.get(uploadDir).toAbsolutePath().normalize();

        try {
            Files.createDirectories(fileStorageLocation);
        } catch (Exception ex) {
            throw new RuntimeException("Could not create upload directory", ex);
        }

        // Normalize file name
        String originalFileName = StringUtils.cleanPath(file.getOriginalFilename());

        // Check if the file's name contains invalid characters
        if (originalFileName.contains("..")) {
            throw new IOException("Invalid path sequence in filename: " + originalFileName);
        }

        // Generate unique filename to avoid conflicts
        String fileExtension = "";
        if (originalFileName.contains(".")) {
            fileExtension = originalFileName.substring(originalFileName.lastIndexOf("."));
        }
        String uniqueFileName = UUID.randomUUID().toString() + fileExtension;

        // Create subdirectory for this menu item
        String subDirectory = "menu-items/" + menuItemId;
        Path targetLocation = fileStorageLocation.resolve(subDirectory);
        Files.createDirectories(targetLocation);

        // Copy file to the target location
        Path filePath = targetLocation.resolve(uniqueFileName);
        Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

        // Return the relative path
        return subDirectory + "/" + uniqueFileName;
    }
}