package com.marketplace.sfu_marketplace.repositories;

import com.marketplace.sfu_marketplace.models.Account;
import com.marketplace.sfu_marketplace.models.Categories;
import com.marketplace.sfu_marketplace.models.Listing;
import com.marketplace.sfu_marketplace.models.ListingStatus;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

// Provide database operations for marketplace listings
public interface ListingRepository extends JpaRepository<Listing, Integer> {

    List<Listing> findByStatus(ListingStatus status);

    List<Listing> findByStatusAndCategoryIn(ListingStatus status, List<Categories> categories);

    List<Listing> findByTitleContainingIgnoreCase(String keyword);

    List<Listing> findByTitleContainingIgnoreCaseAndCategoryIn(String keyword, List<Categories> categories);
    
    List<Listing> findByStatusAndTitleContainingIgnoreCase(ListingStatus status, String keyword);

    List<Listing> findByStatusAndTitleContainingIgnoreCaseAndCategoryIn(ListingStatus status, String keyword, List<Categories> categories);

    List<Listing> findByListingIdIn(List<Integer> listingIds);

    List<Listing> findBySellerAndStatusOrderByDateCreatedDesc(Account seller,ListingStatus status);
}
