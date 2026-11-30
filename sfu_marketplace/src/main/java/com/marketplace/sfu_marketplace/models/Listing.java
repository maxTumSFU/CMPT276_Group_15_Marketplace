
package com.marketplace.sfu_marketplace.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.io.Serializable;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "listings")
public class Listing implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int listingId;

    @NotBlank(message = "Title is required")
    private String title;

    @NotBlank(message = "Description is required")
    private String description;

    @PositiveOrZero(message = "Price cannot be negative")
    private double price;

    @NotNull(message = "Please select an item condition")
    @Enumerated(EnumType.STRING)
    private ItemCondition condition;

    //google maps stuff --------------------------------
    @NotBlank(message = "Location is required")
    private String location;

    private Double latitude;
    private Double longitude;
    //-------------------------------------------

    @NotNull(message = "Please select a category")
    @Enumerated(EnumType.STRING)
    private Categories category;
    // New listings are available by default
    @Enumerated(EnumType.STRING)
    private ListingStatus status = ListingStatus.AVAILABLE;

    // Store date of listing
    private Instant dateCreated;

    // Store the account of the student who created this listing
    @ManyToOne
    @JoinColumn(name = "seller_id", nullable = false)
    private Account seller;

    // Stores photos in the order they were uploaded.
@OneToMany(mappedBy = "listing",
           cascade = CascadeType.ALL,
           orphanRemoval = true)
@OrderBy("photoId ASC")
private List<ListingPhoto> photos = new ArrayList<>();

    public Listing() {
    }

    public Listing(int listingId, String title, String description, double price) {
        this.listingId = listingId;
        this.title = title;
        this.description = description;
        this.price = price;
    }

    // Automatically sets the creation date before saving a new listing
    @PrePersist
    protected void onCreate() {
        if (dateCreated == null) {
            dateCreated = Instant.now();
        }
    }

    public int getListingId() {
        return listingId;
    }

    public void setListingId(int listingId) {
        this.listingId = listingId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public ItemCondition getCondition() {
        return condition;
    }

    public void setCondition(ItemCondition condition) {
        this.condition = condition;
    }

   public Categories getCategory() {
    return category;
    }

    public void setCategory(Categories category) {
        this.category = category;
    }

    public ListingStatus getStatus() {
        return status;
    }

    public void setStatus(ListingStatus status) {
        this.status = status;
    }

    public Instant getDateCreated() {
        return dateCreated;
    }

    public void setDateCreated(Instant dateCreated) {
        this.dateCreated = dateCreated;
    }

    public Account getSeller() {
        return seller;
    }

    public void setSeller(Account seller) {
        this.seller = seller;
    }

    // Returns all photos belonging to this listing.
    public List<ListingPhoto> getPhotos() {
        return photos;
    }

    public void setPhotos(List<ListingPhoto> photos) {
        this.photos = photos;
    }

    //google maps API
    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public Double getLatitude() {
        return latitude;
    }

    public void setLatitude(Double latitude) {
        this.latitude = latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public void setLongitude(Double longitude) {
        this.longitude = longitude;
    }
}
