# PayAtCounter - MenuItem Image Management Feature

Contribution to NexcentrIQ's PayAtCounter restaurant ordering API.

## Overview

Built the image upload and management system for menu items. Users can upload, retrieve, and manage images associated with menu items in the restaurant ordering system.

## Architecture

**Components I developed:**

- **MenuItemImageController** - REST API endpoints for image operations
- **MenuItemImageService** - Business logic for image handling
- **MenuItemImageDTO** - Data transfer object for API responses
- **MenuItemImageRepository** - Database persistence layer

## Features

- Upload images for menu items
- Retrieve images by vendor, store, and menu item ID
- Delete and update operations
- Validation and error handling
- Multi-part file upload support

## Technology Stack

- Spring Boot REST API
- MySQL database
- JPA/Hibernate ORM
- Multipart file handling
- Lombok for code generation

## API Endpoints
GET /api/vendors/{vendorId}/stores/{storeId}/menu-items/{menuItemId}/images
Retrieve all images for a specific menu item
POST /api/vendors/{vendorId}/stores/{storeId}/menu-items/{menuItemId}/images
Upload a new image for a menu item
DELETE /api/vendors/{vendorId}/stores/{storeId}/menu-items/{menuItemId}/images/{imageId}
Delete a specific image
PUT /api/vendors/{vendorId}/stores/{storeId}/menu-items/{menuItemId}/images/{imageId}
Update image details
## Code Samples

See `code-samples/` folder for implementation files:
- MenuItemImageController.java
- MenuItemImageService.java
- MenuItemImageDTO.java
- MenuItemImageRepository.java

## Key Implementation Details

### Controller
- Handles multipart file uploads
- Validates file types and size
- Returns structured API responses

### Service
- Business logic for image operations
- File storage management
- Error handling and validation

### Database
- Stores image metadata
- Links images to menu items
- Maintains relationships to vendors and stores

## Project Context

Contributed to NexcentrIQ's PayAtCounter API as part of development team.

**Original Repository:** https://github.com/NexcentrIQ/PayAtCounter_API
**Branch:** MenuItemImages

## Technologies Used

- Spring Boot 2.x
- Spring Data JPA
- MySQL 8.0
- Lombok
- Maven

