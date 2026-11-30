package com.marketplace.sfu_marketplace.controllers;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import com.marketplace.sfu_marketplace.models.Listing;
import com.marketplace.sfu_marketplace.repositories.ListingRepository;
import com.marketplace.sfu_marketplace.models.ListingStatus;
import org.springframework.ui.Model;
import java.util.List;
import com.marketplace.sfu_marketplace.models.Account;
import com.marketplace.sfu_marketplace.repositories.AccountRepository;
import jakarta.servlet.http.HttpSession;
import com.marketplace.sfu_marketplace.models.Categories;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.Set;
import java.util.stream.Collectors;
import com.marketplace.sfu_marketplace.models.Review;
import com.marketplace.sfu_marketplace.repositories.ReviewRepository;

@Controller 
public class ListingBrowseController {
    
    private final ListingRepository listingRepo;
    private final AccountRepository accountRepo;
    private final ReviewRepository reviewRepo;

    public ListingBrowseController(
        ListingRepository listingRepo,
        AccountRepository accountRepo,
        ReviewRepository reviewRepo) {

    this.listingRepo = listingRepo;
    this.accountRepo = accountRepo;
    this.reviewRepo = reviewRepo;
}

    
    // Shows available listings, optionally filtered by category
    @GetMapping("/listings")
        @Transactional(readOnly = true)
        public String getListings(
        @RequestParam(name = "categories", required = false)
        List<Categories> selectedCategories,
        Model model,
        @RequestParam(name = "q", defaultValue = "") String q,
        HttpSession session) {

    if (selectedCategories == null) {
        selectedCategories = List.of();
    }

    String keyword = q.strip();
    boolean hasKeyword = !keyword.isEmpty();
    boolean hasCategories = !selectedCategories.isEmpty();

    List<Listing> listings;

    if (hasKeyword && hasCategories) {
        listings = listingRepo.findByStatusAndTitleContainingIgnoreCaseAndCategoryIn(
                ListingStatus.AVAILABLE, keyword, selectedCategories);
    } else if (hasKeyword) {
        listings = listingRepo.findByStatusAndTitleContainingIgnoreCase(
                ListingStatus.AVAILABLE, keyword);
    } else if (hasCategories) {
        listings = listingRepo.findByStatusAndCategoryIn(
                ListingStatus.AVAILABLE, selectedCategories);
    } else {
        listings = listingRepo.findByStatus(ListingStatus.AVAILABLE);
    }

    model.addAttribute("q", keyword);
    model.addAttribute("listings", listings);
    model.addAttribute("categories", Categories.values());
    model.addAttribute("selectedCategories", selectedCategories);

    Account sessionAccount = (Account) session.getAttribute("session_account");
Set<Integer> favouriteIds = Set.of();

    if (sessionAccount != null) {
        favouriteIds = accountRepo.findById(sessionAccount.getAccountId())
                .map(account -> account.getFavourites().stream()
                        .map(Listing::getListingId)
                        .collect(Collectors.toSet()))
                .orElseGet(Set::of);
    }

    model.addAttribute("favouriteIds", favouriteIds);

    return "listings-page";
}


  
    // Shows a specific listing
    @GetMapping("/listings/{id}")
    @Transactional(readOnly = true)
    public String showListing(
            @PathVariable("id") int id,
            Model model,
            HttpSession session) {

        Listing listing = listingRepo.findById(id).orElse(null);

        if (listing == null) {
            return "redirect:/listings";
        }

        // Get the seller's reviews
        List<Review> sellerReviews = reviewRepo.findBySeller(listing.getSeller());

        // Calculate the seller's average rating
        double averageRating = sellerReviews.stream()
                .mapToInt(Review::getRating)
                .average()
                .orElse(0.0);

        boolean isFavourite = false;

        Account sessionAccount =
                (Account) session.getAttribute("session_account");

        if (sessionAccount != null) {
            Account account = accountRepo
                    .findById(sessionAccount.getAccountId())
                    .orElse(null);

            if (account != null) {
                isFavourite = account.getFavourites()
                        .stream()
                        .anyMatch(fav -> fav.getListingId() == id);
            }
        }

        boolean isOwner = false;

        if (sessionAccount != null) {
            Account account = accountRepo.findById(sessionAccount.getAccountId()).orElse(null);

            if (account != null) {
                isOwner = account.getListingIds().contains(id);
            }
        }

        model.addAttribute("isOwner", isOwner);
        model.addAttribute("isFavourite", isFavourite);
        model.addAttribute("listing", listing);
        model.addAttribute("sessionAccount", sessionAccount);
        model.addAttribute("sellerReviews", sellerReviews);
        model.addAttribute("averageRating", averageRating); 

        return "listing-detail";
    }
}