package com.marketplace.sfu_marketplace.controllers;

import com.marketplace.sfu_marketplace.models.Account;
import com.marketplace.sfu_marketplace.models.Listing;
import com.marketplace.sfu_marketplace.models.ListingStatus;
import com.marketplace.sfu_marketplace.models.Review;

import com.marketplace.sfu_marketplace.repositories.AccountRepository;
import com.marketplace.sfu_marketplace.repositories.ListingRepository;
import com.marketplace.sfu_marketplace.repositories.ReviewRepository;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
public class SellerPageController {

    private final AccountRepository accountRepository;
    private final ListingRepository listingRepository;
    private final ReviewRepository reviewRepository;

    public SellerPageController(
            AccountRepository accountRepository,
            ListingRepository listingRepository,
            ReviewRepository reviewRepository) {

        this.accountRepository = accountRepository;
        this.listingRepository = listingRepository;
        this.reviewRepository = reviewRepository;
    }

    @GetMapping("/sellers/{id}")
    public String showSellerPage(
            @PathVariable int id,
            @RequestParam(defaultValue = "listings") String tab,
            Model model,
            HttpSession session) {

        // Find the seller's account
        Account seller = accountRepository.findById(id).orElse(null);

        if (seller == null) {
            return "redirect:/listings";
        }

        // Only allow the two available tabs
        if (!tab.equals("listings") && !tab.equals("reviews")) {
            tab = "listings";
        }

        // Get the seller's available listings
        List<Listing> listings =
                listingRepository.findBySellerAndStatusOrderByDateCreatedDesc(
                        seller,
                        ListingStatus.AVAILABLE
                );

        // Get the seller's reviews
        List<Review> reviews = reviewRepository.findBySeller(seller);

        // Calculate the average rating
        double averageRating = reviews.stream()
                .mapToInt(Review::getRating)
                .average()
                .orElse(0.0);

        // Get the currently logged-in account
        Account account = (Account) session.getAttribute("session_account");

        // Check whether the current user has already reviewed this seller
        boolean alreadyReviewed = false;

        if (account != null) {
            alreadyReviewed =
                    reviewRepository.existsByRaterAndSeller(account, seller);
        }

        // Send the information to seller-page.html
        model.addAttribute("seller", seller);
        model.addAttribute("listings", listings);
        model.addAttribute("reviews", reviews);
        model.addAttribute("averageRating", averageRating);
        model.addAttribute("account", account);
        model.addAttribute("alreadyReviewed", alreadyReviewed);
        model.addAttribute("review", new Review());
        model.addAttribute("activeTab", tab);

        return "seller-page";
    }
}