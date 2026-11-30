
package com.marketplace.sfu_marketplace.controllers;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;

import com.marketplace.sfu_marketplace.models.Account;
import com.marketplace.sfu_marketplace.models.AccountRole;
import com.marketplace.sfu_marketplace.models.Listing;
import com.marketplace.sfu_marketplace.models.ListingStatus;
import com.marketplace.sfu_marketplace.models.ListingPhoto;
import com.marketplace.sfu_marketplace.models.Categories;

import com.marketplace.sfu_marketplace.repositories.AccountRepository;
import com.marketplace.sfu_marketplace.repositories.ListingRepository;
import com.marketplace.sfu_marketplace.repositories.ListingPhotoRepository;
import com.marketplace.sfu_marketplace.repositories.MessageRepository;

import com.marketplace.sfu_marketplace.services.GoogleMapsService;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import org.springframework.web.multipart.MultipartFile;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;

@Controller
public class ListingController {

    private final ListingRepository listingRepository;
    private final AccountRepository accountRepository;
    private final ListingPhotoRepository listingPhotoRepository;
    private final MessageRepository messageRepository;
    private final GoogleMapsService googleMapsService;
    private final Cloudinary cloudinary;

    // Maximum number of photos is 10/listing
    private static final int MAX_PHOTOS = 10;

    // Maximum size allowed for each photo is 5MB
    private static final long MAX_PHOTO_SIZE = 5 * 1024 * 1024;

    public ListingController(
            ListingRepository listingRepository,
            AccountRepository accountRepository,
            ListingPhotoRepository listingPhotoRepository,
            MessageRepository messageRepository,
            GoogleMapsService googleMapsService,
            Cloudinary cloudinary) {

        this.listingRepository = listingRepository;
        this.accountRepository = accountRepository;
        this.listingPhotoRepository = listingPhotoRepository;
        this.messageRepository = messageRepository;
        this.googleMapsService = googleMapsService;
        this.cloudinary = cloudinary;
    }

    @ModelAttribute("categories")
    public Categories[] populateCategories() {
        return Categories.values();
    }

    // Displays the create listing form
    @GetMapping("/listings/new")
    public String showCreateListingForm(
            Model model, HttpSession session) {

        Account account =
                (Account) session.getAttribute("session_account");

        if (account == null) {
            return "redirect:/login";
        }

        model.addAttribute("listing", new Listing());

        return "create-listing";
    }

    // Displays the edit listing form
    @GetMapping("/listings/{id}/edit")
    public String showEditListingForm(
            @PathVariable int id,
            Model model,
            HttpSession session) {

        Account sessionAccount =
                (Account) session.getAttribute("session_account");

        if (sessionAccount == null) {
            return "redirect:/login";
        }

        Account account = accountRepository.findById(
                sessionAccount.getAccountId()).orElse(null);

        if (account == null) {
            return "redirect:/login";
        }

        Listing listing = listingRepository.findById(id).orElse(null);

        if (listing == null) {
            return "redirect:/listings";
        }

        // Only the owner can edit the listing
        if (!account.getListingIds().contains(id)) {
            return "redirect:/listings";
        }

        model.addAttribute("listing", listing);

        // Load the listing's existing photos
        List<ListingPhoto> existingPhotos =
                listingPhotoRepository.findByListingOrderByPhotoIdAsc(listing);

        model.addAttribute("existingPhotos", existingPhotos);

        return "edit-listing";
    }

    // Saves changes to an existing listing
    @PostMapping("/listings/{id}/edit")
    public String updateListing(
            @PathVariable int id,
            @Valid @ModelAttribute("listing") Listing formListing,
            BindingResult result,
            @RequestParam(value = "uploadedPhotos", required = false)
            List<MultipartFile> photos,
            @RequestParam(value = "removedPhotoIds", required = false)
            List<Integer> removedPhotoIds,
            HttpSession session,
            Model model) {

        // Check whether the user is logged in
        Account sessionAccount =
                (Account) session.getAttribute("session_account");

        if (sessionAccount == null) {
            return "redirect:/login";
        }

        // Get the account from the database
        Account account = accountRepository.findById(
                sessionAccount.getAccountId()).orElse(null);

        if (account == null) {
            return "redirect:/login";
        }

        // Find the existing listing
        Listing listing = listingRepository.findById(id).orElse(null);

        if (listing == null) {
            return "redirect:/listings";
        }

        // Only the owner can edit the listing
        if (!account.getListingIds().contains(id)) {
            return "redirect:/listings";
        }

        // Load the existing photos
        List<ListingPhoto> existingPhotos =
                listingPhotoRepository.findByListingOrderByPhotoIdAsc(listing);

        model.addAttribute("existingPhotos", existingPhotos);

        // Store photo IDs selected for removal
        Set<Integer> photoIdsToRemove = new HashSet<>();

        if (removedPhotoIds != null) {
            for (Integer photoId : removedPhotoIds) {

                boolean belongsToListing = false;

                for (ListingPhoto existingPhoto : existingPhotos) {
                    if (existingPhoto.getPhotoId() == photoId) {
                        belongsToListing = true;
                        break;
                    }
                }

                // Do not allow removal of photos from another listing
                if (!belongsToListing) {
                    model.addAttribute("photoError",
                            "Invalid photo selected. Please try again.");

                    return "edit-listing";
                }

                photoIdsToRemove.add(photoId);
            }
        }

        // Check for form validation errors
        if (result.hasErrors()) {
            return "edit-listing";
        }

        // Remove empty photo entries
        List<MultipartFile> selectedPhotos = new ArrayList<>();

        if (photos != null) {
            for (MultipartFile photo : photos) {
                if (photo != null && !photo.isEmpty()) {
                    selectedPhotos.add(photo);
                }
            }
        }

        // Calculate the number of photos remaining after removals
        int remainingPhotoCount =
                existingPhotos.size() - photoIdsToRemove.size();

        // Check the total number of photos
        if (remainingPhotoCount + selectedPhotos.size() > MAX_PHOTOS) {
            model.addAttribute("photoError",
                    "You can have a maximum of 10 photos per listing.");

            return "edit-listing";
        }

        // Update the listing location on the map
        double[] coordinates;

        try {
            coordinates = googleMapsService.geocodeAddress(
                    formListing.getLocation());

        } catch (IOException e) {
            model.addAttribute("photoError",
                    "Could not find that location. Please enter a more specific address.");

            return "edit-listing";

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

            model.addAttribute("photoError",
                    "The location lookup was interrupted. Please try again.");

            return "edit-listing";
        }

        List<String> uploadedImagePaths = new ArrayList<>();
        List<String> uploadedPublicIds = new ArrayList<>();

        try {
            // Validate and upload any new photos
            for (MultipartFile photo : selectedPhotos) {

                String contentType = photo.getContentType();

                // Allow JPG, PNG, and WebP files
                if (!"image/jpeg".equals(contentType)
                        && !"image/png".equals(contentType)
                        && !"image/webp".equals(contentType)) {

                    deleteCloudinaryImages(uploadedPublicIds);

                    model.addAttribute("photoError",
                            "Only JPG, PNG, and WebP photos are allowed.");

                    return "edit-listing";
                }

                // Check the maximum size of each photo
                if (photo.getSize() > MAX_PHOTO_SIZE) {

                    deleteCloudinaryImages(uploadedPublicIds);

                    model.addAttribute("photoError",
                            "Each photo must be 5 MB or smaller.");

                    return "edit-listing";
                }

                // Upload the photo to Cloudinary
                Map<?, ?> uploadResult = cloudinary.uploader().upload(
                        photo.getBytes(),
                        ObjectUtils.asMap(
                                "folder", "sfu-marketplace/listings"
                        )
                );

                uploadedImagePaths.add(
                        (String) uploadResult.get("secure_url"));

                uploadedPublicIds.add(
                        (String) uploadResult.get("public_id"));
            }

            // Update only the editable listing information
            listing.setTitle(formListing.getTitle());
            listing.setDescription(formListing.getDescription());
            listing.setPrice(formListing.getPrice());
            listing.setCondition(formListing.getCondition());
            listing.setLocation(formListing.getLocation());
            listing.setCategory(formListing.getCategory());

            // Update the map coordinates
            listing.setLatitude(coordinates[0]);
            listing.setLongitude(coordinates[1]);

            // Save the updated listing
            listingRepository.save(listing);

            // Add new photos without removing existing ones
            for (String imagePath : uploadedImagePaths) {

                ListingPhoto listingPhoto = new ListingPhoto();

                listingPhoto.setImagePath(imagePath);
                listingPhoto.setListing(listing);

                listingPhotoRepository.save(listingPhoto);
            }

            // Remove selected photos from the database and Cloudinary
            for (ListingPhoto existingPhoto : existingPhotos) {

                if (photoIdsToRemove.contains(
                        existingPhoto.getPhotoId())) {

                    String imagePath = existingPhoto.getImagePath();

                    // Delete the photo record from the database
                    listingPhotoRepository.delete(existingPhoto);

                    // Delete the corresponding Cloudinary image
                    deleteCloudinaryImageByUrl(imagePath);
                }
            }

            // Open the updated listing details page
            return "redirect:/listings/" + id;

        } catch (Exception e) {

            System.out.println("LISTING UPDATE ERROR:");
            e.printStackTrace();

            // Remove newly uploaded photos if an error occurs
            deleteCloudinaryImages(uploadedPublicIds);

            model.addAttribute("photoError",
                    "The listing could not be updated. Please try again.");

            return "edit-listing";
        }
    }

    // Receives, validates, and saves a new listing
    @PostMapping("/listings")
    public String createListing(
            @Valid @ModelAttribute("listing") Listing listing,
            BindingResult result,
            @RequestParam(value = "uploadedPhotos", required = false)
            List<MultipartFile> photos,
            HttpSession session,
            Model model) {

        System.out.println("PUBLISH LISTING REQUEST RECEIVED");

        // Check whether the user is logged in
        Account sessionAccount =
                (Account) session.getAttribute("session_account");

        if (sessionAccount == null) {
            System.out.println("ERROR: User is not logged in");
            return "redirect:/login";
        }

        if (result.hasErrors()) {
            System.out.println("LISTING VALIDATION FAILED:");

            result.getAllErrors().forEach(error ->
                    System.out.println(error));

            return "create-listing";
        }

        System.out.println("LISTING VALIDATION PASSED");

        Account account = accountRepository.findById(
                sessionAccount.getAccountId()).orElse(null);

        if (account == null) {
            System.out.println("ERROR: Account not found");
            session.invalidate();
            return "redirect:/login";
        }

        // Remove empty photo entries
        List<MultipartFile> selectedPhotos = new ArrayList<>();

        if (photos != null) {
            for (MultipartFile photo : photos) {
                if (photo != null && !photo.isEmpty()) {
                    selectedPhotos.add(photo);
                }
            }
        }

        System.out.println("NUMBER OF PHOTOS: " + selectedPhotos.size());

        // Check the maximum number of photos
        if (selectedPhotos.size() > MAX_PHOTOS) {
            model.addAttribute("photoError",
                    "You can upload a maximum of 10 photos.");

            return "create-listing";
        }

        List<String> savedImagePaths = new ArrayList<>();
        List<String> uploadedPublicIds = new ArrayList<>();

        try {
            // Validate and upload each selected photo
            for (MultipartFile photo : selectedPhotos) {

                String contentType = photo.getContentType();

                // Allow JPG, PNG, and WebP files
                if (!"image/jpeg".equals(contentType)
                        && !"image/png".equals(contentType)
                        && !"image/webp".equals(contentType)) {

                    model.addAttribute("photoError",
                            "Only JPG, PNG, and WebP photos are allowed.");

                    deleteCloudinaryImages(uploadedPublicIds);

                    return "create-listing";
                }

                // Check the maximum size of each photo
                if (photo.getSize() > MAX_PHOTO_SIZE) {
                    model.addAttribute("photoError",
                            "Each photo must be 5 MB or smaller.");

                    deleteCloudinaryImages(uploadedPublicIds);

                    return "create-listing";
                }

                // Upload the photo to Cloudinary
                Map<?, ?> uploadResult = cloudinary.uploader().upload(
                        photo.getBytes(),
                        ObjectUtils.asMap(
                                "folder", "sfu-marketplace/listings"
                        )
                );

                // Get the permanent image URL and Cloudinary public ID
                String secureUrl =
                        (String) uploadResult.get("secure_url");

                String publicId =
                        (String) uploadResult.get("public_id");

                // Store the URL and public ID for later use
                savedImagePaths.add(secureUrl);
                uploadedPublicIds.add(publicId);
            }

        } catch (Exception e) {

            System.out.println("CLOUDINARY PHOTO UPLOAD ERROR:");
            e.printStackTrace();

            // Remove photos already uploaded if an error occurs
            deleteCloudinaryImages(uploadedPublicIds);

            model.addAttribute("photoError",
                    "There was a problem uploading your photos. Please try again.");

            return "create-listing";
        }

        // Get the two coordinates for the map
        double[] coordinates;

        try {
            coordinates = googleMapsService.geocodeAddress(
                    listing.getLocation());

        } catch (IOException e) {
            System.out.println("GEOCODING ERROR: " + e.getMessage());

            deleteCloudinaryImages(uploadedPublicIds);

            model.addAttribute("photoError",
                    "Could not find that location. Please enter a more specific address.");

            return "create-listing";

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

            deleteCloudinaryImages(uploadedPublicIds);

            model.addAttribute("photoError",
                    "The location lookup was interrupted. Please try again.");

            return "create-listing";
        }

        try {
            listing.setLatitude(coordinates[0]);
            listing.setLongitude(coordinates[1]);

            // Set the seller account
            listing.setSeller(account);

            // Save the listing
            Listing savedListing = listingRepository.save(listing);

            System.out.println("LISTING SAVED WITH ID: "
                    + savedListing.getListingId());

            // Save each Cloudinary image URL and connect it to the listing
            for (String imagePath : savedImagePaths) {

                ListingPhoto listingPhoto = new ListingPhoto();

                listingPhoto.setImagePath(imagePath);
                listingPhoto.setListing(savedListing);

                listingPhotoRepository.save(listingPhoto);
            }

            account.addListingId(savedListing.getListingId());
            accountRepository.save(account);

            System.out.println("LISTING PUBLISHED SUCCESSFULLY");

            // Open the newly created listing details page
            return "redirect:/listings/" + savedListing.getListingId();

        } catch (Exception e) {

            System.out.println("LISTING SAVE ERROR:");
            e.printStackTrace();

            // Remove Cloudinary photos if saving the listing fails
            deleteCloudinaryImages(uploadedPublicIds);

            model.addAttribute("photoError",
                    "The listing could not be saved. Please try again.");

            return "create-listing";
        }
    }

    // Changes a listing between AVAILABLE and SOLD
@PostMapping("/listings/{id}/status")
public String toggleListingStatus(
        @PathVariable int id,
        HttpSession session) {

    Account sessionAccount =
            (Account) session.getAttribute("session_account");

    if (sessionAccount == null) {
        return "redirect:/login";
    }

    Account account = accountRepository.findById(
            sessionAccount.getAccountId()).orElse(null);

    if (account == null) {
        return "redirect:/login";
    }

    Listing listing = listingRepository.findById(id).orElse(null);

    if (listing == null) {
        return "redirect:/my-listings";
    }

    // Only the listing owner can change its status
    if (!account.getListingIds().contains(id)) {
        return "redirect:/listings";
    }

    // Switch between AVAILABLE and SOLD
    if (listing.getStatus() == ListingStatus.AVAILABLE) {
        listing.setStatus(ListingStatus.SOLD);
    } else {
        listing.setStatus(ListingStatus.AVAILABLE);
    }

    listingRepository.save(listing);

    return "redirect:/my-listings";
}

    // Deletes a listing if the user is its owner or an admin
    @Transactional
    @PostMapping("/listings/{id}/delete")
    public String deleteListing(
            @PathVariable int id, HttpSession session) {

        Account sessionAccount =
                (Account) session.getAttribute("session_account");

        if (sessionAccount == null) {
            return "redirect:/login";
        }

        // Fetch account from the database
        Account account = accountRepository.findById(
                sessionAccount.getAccountId()).orElse(null);

        if (account == null) {
            return "redirect:/login";
        }

        Listing listing = listingRepository.findById(id).orElse(null);

        if (listing == null) {
            return "redirect:/listings";
        }

        boolean isAdmin = account.getRole() == AccountRole.ADMIN;
        boolean isOwner = account.getListingIds().contains(id);

        if (!isAdmin && !isOwner) {
            return "redirect:/listings";
        }

        // Remove the listing ID from the owner's account
        // This prevents ghost listings
       List<Account> accounts = accountRepository.findAll();

        for (Account a : accounts) {
            if (a.getListingIds().contains(id)) {
                a.removeListingId(id);
            }

            a.getFavourites().removeIf(favourite -> favourite.getListingId() == id);
        }

        // Write the account and favourite changes before deleting the listing.
        accountRepository.flush();

        messageRepository.deleteByListing_ListingId(id);
        listingRepository.delete(listing);

        return "redirect:/listings";
    }

    // Extracts the Cloudinary public ID from a stored image URL
    private String extractCloudinaryPublicId(String imageUrl) {

        try {
            String path = URI.create(imageUrl).getPath();

            int uploadIndex = path.indexOf("/upload/");

            if (uploadIndex == -1) {
                return null;
            }

            String publicIdPath =
                    path.substring(uploadIndex + "/upload/".length());

            String[] parts = publicIdPath.split("/");

            // Skip the Cloudinary version segment, if present
            if (parts.length > 0 && parts[0].matches("v\\d+")) {
                publicIdPath = publicIdPath.substring(
                        parts[0].length() + 1);
            }

            // Remove the file extension
            int extensionIndex = publicIdPath.lastIndexOf('.');

            if (extensionIndex != -1) {
                publicIdPath =
                        publicIdPath.substring(0, extensionIndex);
            }

            return publicIdPath;

        } catch (Exception e) {
            System.out.println("Could not extract Cloudinary public ID.");
            return null;
        }
    }

    // Deletes a selected existing photo from Cloudinary
    private void deleteCloudinaryImageByUrl(String imageUrl) {

        String publicId = extractCloudinaryPublicId(imageUrl);

        if (publicId == null || publicId.isBlank()) {
            System.out.println("Could not identify Cloudinary photo.");
            return;
        }

        try {
            cloudinary.uploader().destroy(
                    publicId,
                    ObjectUtils.emptyMap()
            );

        } catch (Exception e) {
            System.out.println("Could not delete Cloudinary photo.");
            e.printStackTrace();
        }
    }

    // Deletes uploaded Cloudinary photos if an error occurs
    private void deleteCloudinaryImages(List<String> publicIds) {

        for (String publicId : publicIds) {
            try {
                cloudinary.uploader().destroy(
                        publicId,
                        ObjectUtils.emptyMap()
                );

            } catch (Exception e) {
                System.out.println(
                        "Could not delete Cloudinary photo: " + publicId
                );
            }
        }
    }
}

