package com.marketplace.sfu_marketplace.controllers;

import com.marketplace.sfu_marketplace.models.Account;
import com.marketplace.sfu_marketplace.models.Listing;
import com.marketplace.sfu_marketplace.models.ListingStatus;
import com.marketplace.sfu_marketplace.models.Review;

import com.marketplace.sfu_marketplace.repositories.AccountRepository;
import com.marketplace.sfu_marketplace.repositories.ListingRepository;
import com.marketplace.sfu_marketplace.repositories.ReviewRepository;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
public class ReviewController {

    private final ReviewRepository reviewRepository;
    private final AccountRepository accountRepository;
    private final ListingRepository listingRepository;

    public ReviewController(
            ReviewRepository reviewRepository,
            AccountRepository accountRepository,
            ListingRepository listingRepository) {

        this.reviewRepository = reviewRepository;
        this.accountRepository = accountRepository;
        this.listingRepository = listingRepository;
    }

    // Keep the old reviews URL working
    // It now redirects to the Reviews tab on the new seller page
    @GetMapping("/reviews/{sellerId}")
    public String showReviews(@PathVariable int sellerId) {

        return "redirect:/sellers/" + sellerId + "?tab=reviews";
    }

    // Submit a review from the new seller page
    @PostMapping("/sellers/{sellerId}/reviews")
    public String submitReview(
            @PathVariable int sellerId,
            @Valid @ModelAttribute("review") Review review,
            BindingResult result,
            HttpSession session,
            Model model) {

        Account sessionAccount =
                (Account) session.getAttribute("session_account");

        // User must be logged in
        if (sessionAccount == null) {
            return "redirect:/login";
        }

        Account seller = accountRepository.findById(sellerId).orElse(null);

        if (seller == null) {
            return "redirect:/listings";
        }

        // Prevent users from reviewing themselves
        if (sessionAccount.getAccountId() == sellerId) {
            return "redirect:/sellers/" + sellerId + "?tab=reviews";
        }

        // Prevent duplicate reviews
        if (reviewRepository.existsByRaterAndSeller(sessionAccount, seller)) {
            return "redirect:/sellers/" + sellerId + "?tab=reviews";
        }

        // If validation fails, redisplay the seller page with errors
        if (result.hasErrors()) {

            List<Review> reviews = reviewRepository.findBySeller(seller);

            List<Listing> listings =
                    listingRepository.findBySellerAndStatusOrderByDateCreatedDesc(
                            seller,
                            ListingStatus.AVAILABLE
                    );

            double averageRating = reviews.stream()
                    .mapToInt(Review::getRating)
                    .average()
                    .orElse(0.0);

            model.addAttribute("seller", seller);
            model.addAttribute("reviews", reviews);
            model.addAttribute("listings", listings);
            model.addAttribute("averageRating", averageRating);
            model.addAttribute("account", sessionAccount);
            model.addAttribute("alreadyReviewed", false);
            model.addAttribute("activeTab", "reviews");

            // Keep the submitted review so the user doesn't lose their input
            // Spring also exposes the BindingResult for Thymeleaf validation
            model.addAttribute("review", review);

            return "seller-page";
        }

        // Connect the review to its author and seller
        review.setRater(sessionAccount);
        review.setSeller(seller);

        // Save the review
        reviewRepository.save(review);

        // Redirect to the Reviews tab after successful submission
        return "redirect:/sellers/" + sellerId + "?tab=reviews";
    }
}