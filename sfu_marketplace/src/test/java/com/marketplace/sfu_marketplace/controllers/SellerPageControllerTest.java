package com.marketplace.sfu_marketplace.controllers;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.view.RedirectView;

import com.marketplace.sfu_marketplace.models.Account;
import com.marketplace.sfu_marketplace.models.ListingStatus;
import com.marketplace.sfu_marketplace.models.Review;
import com.marketplace.sfu_marketplace.repositories.AccountRepository;
import com.marketplace.sfu_marketplace.repositories.ListingRepository;
import com.marketplace.sfu_marketplace.repositories.ReviewRepository;

public class SellerPageControllerTest {

    private MockMvc mockMvc;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private ListingRepository listingRepository;

    @Mock
    private ReviewRepository reviewRepository;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        mockMvc = MockMvcBuilders
                .standaloneSetup(
                        new SellerPageController(
                                accountRepository,
                                listingRepository,
                                reviewRepository
                        )
                )
                .setViewResolvers((viewName, locale) -> {
                    if (viewName.startsWith("redirect:")) {
                        return new RedirectView(viewName.substring("redirect:".length()));
                    }
                    return (model, request, response) -> {};
                })
                .build();
    }

    // Shows the seller's listings tab by default
    @Test
    void testShowSellerPage() throws Exception {

        Account seller = mock(Account.class);

        Review review1 = new Review(5, "Great seller");
        Review review2 = new Review(3, "Good seller");
        List<Review> reviews = List.of(review1, review2);

        when(accountRepository.findById(1))
                .thenReturn(Optional.of(seller));

        when(listingRepository.findBySellerAndStatusOrderByDateCreatedDesc(
                seller, ListingStatus.AVAILABLE))
                .thenReturn(List.of());

        when(reviewRepository.findBySeller(seller))
                .thenReturn(reviews);

        mockMvc.perform(get("/sellers/1"))

                .andExpect(status().isOk())
                .andExpect(view().name("seller-page"))
                .andExpect(model().attribute("seller", seller))
                .andExpect(model().attribute("reviews", reviews))
                .andExpect(model().attribute("averageRating", 4.0))
                .andExpect(model().attribute("activeTab", "listings"))
                .andExpect(model().attribute("alreadyReviewed", false));
    }

    // Shows the reviews tab when requested
    @Test
    void testShowReviewsTab() throws Exception {

        Account seller = mock(Account.class);

        when(accountRepository.findById(1))
                .thenReturn(Optional.of(seller));

        when(listingRepository.findBySellerAndStatusOrderByDateCreatedDesc(
                seller, ListingStatus.AVAILABLE))
                .thenReturn(List.of());

        when(reviewRepository.findBySeller(seller))
                .thenReturn(List.of());

        mockMvc.perform(get("/sellers/1")
                .param("tab", "reviews"))

                .andExpect(status().isOk())
                .andExpect(view().name("seller-page"))
                .andExpect(model().attribute("activeTab", "reviews"));
    }

    // Checks whether the logged-in user has already reviewed the seller
    @Test
    void testAlreadyReviewedSeller() throws Exception {

        Account seller = mock(Account.class);
        Account reviewer = mock(Account.class);

        when(accountRepository.findById(1))
                .thenReturn(Optional.of(seller));

        when(listingRepository.findBySellerAndStatusOrderByDateCreatedDesc(
                seller, ListingStatus.AVAILABLE))
                .thenReturn(List.of());

        when(reviewRepository.findBySeller(seller))
                .thenReturn(List.of());

        when(reviewRepository.existsByRaterAndSeller(reviewer, seller))
                .thenReturn(true);

        MockHttpSession session = new MockHttpSession();
        session.setAttribute("session_account", reviewer);

        mockMvc.perform(get("/sellers/1").session(session))

                .andExpect(status().isOk())
                .andExpect(model().attribute("account", reviewer))
                .andExpect(model().attribute("alreadyReviewed", true));

        verify(reviewRepository).existsByRaterAndSeller(reviewer, seller);
    }

    // Redirects if the seller does not exist
    @Test
    void testShowMissingSeller() throws Exception {

        when(accountRepository.findById(999))
                .thenReturn(Optional.empty());

        mockMvc.perform(get("/sellers/999"))

                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/listings"));

        verifyNoInteractions(listingRepository, reviewRepository);
    }
}