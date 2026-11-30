package com.marketplace.sfu_marketplace.controllers;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.view.RedirectView;

import com.marketplace.sfu_marketplace.models.Listing;
import com.marketplace.sfu_marketplace.models.ListingStatus;
import com.marketplace.sfu_marketplace.repositories.AccountRepository;
import com.marketplace.sfu_marketplace.repositories.ListingRepository;
import com.marketplace.sfu_marketplace.repositories.ReviewRepository;
import com.marketplace.sfu_marketplace.models.Review;

public class ListingBrowseControllerTest {

    private MockMvc mockMvc;

    @Mock
    private ListingRepository listingRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private ReviewRepository reviewRepository;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        mockMvc = MockMvcBuilders
                .standaloneSetup(
                        new ListingBrowseController(listingRepository, accountRepository, reviewRepository)
                )
                .setViewResolvers((viewName, locale) -> {
                    if (viewName.startsWith("redirect:")) {
                        return new RedirectView(viewName.substring("redirect:".length()));
                    }
                    return (model, request, response) -> {};
                })
                .build();
    }

    // Shows all available listings by default
    @Test
    void testShowAllListings() throws Exception {

        Listing listing = new Listing();
        List<Listing> listings = List.of(listing);

        when(listingRepository.findByStatus(ListingStatus.AVAILABLE))
                .thenReturn(listings);

        mockMvc.perform(get("/listings"))

                .andExpect(status().isOk())
                .andExpect(view().name("listings-page"))
                .andExpect(model().attribute("listings", listings))
                .andExpect(model().attribute("favouriteIds", Set.of()));

        verify(listingRepository).findByStatus(ListingStatus.AVAILABLE);
    }

    // Redirects if the requested listing does not exist
    @Test
    void testShowMissingListing() throws Exception {

        when(listingRepository.findById(999))
                .thenReturn(Optional.empty());

        mockMvc.perform(get("/listings/999"))

                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/listings"));

        verifyNoInteractions(accountRepository, reviewRepository);
    }

    // Shows listing details and the seller's average rating
    @Test
    void testShowListingDetails() throws Exception {

        Listing listing = new Listing();

        List<Review> reviews = List.of(
                new Review(5, "Great seller"),
                new Review(3, "Good seller")
        );

        when(listingRepository.findById(10))
                .thenReturn(Optional.of(listing));

        when(reviewRepository.findBySeller(listing.getSeller()))
                .thenReturn(reviews);

        mockMvc.perform(get("/listings/10"))

                .andExpect(status().isOk())
                .andExpect(view().name("listing-detail"))
                .andExpect(model().attribute("listing", listing))
                .andExpect(model().attribute("sellerReviews", reviews))
                .andExpect(model().attribute("averageRating", 4.0))
                .andExpect(model().attribute("isFavourite", false))
                .andExpect(model().attribute("isOwner", false));

        verify(reviewRepository).findBySeller(listing.getSeller());
    }
}
