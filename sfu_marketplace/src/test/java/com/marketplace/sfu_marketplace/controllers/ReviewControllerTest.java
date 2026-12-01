package com.marketplace.sfu_marketplace.controllers;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.marketplace.sfu_marketplace.models.Account;
import com.marketplace.sfu_marketplace.models.Review;
import com.marketplace.sfu_marketplace.repositories.AccountRepository;
import com.marketplace.sfu_marketplace.repositories.ListingRepository;
import com.marketplace.sfu_marketplace.repositories.ReviewRepository;

public class ReviewControllerTest {

    private MockMvc mockMvc;

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private ListingRepository listingRepository;

    @BeforeEach
    void setUp() {

        MockitoAnnotations.openMocks(this);

        ReviewController controller = new ReviewController(
                reviewRepository,
                accountRepository,
                listingRepository
        );

        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    // Helper method to create accounts
    private Account createAccount(int id, String username) {

        Account account = new Account();

        account.setAccountId(id);
        account.setUsername(username);
        account.setEmail(username + "@example.com");

        return account;
    }

    // Test displaying reviews redirects to the new seller page
    @Test
    void testShowReviews() throws Exception {

        mockMvc.perform(get("/reviews/1"))

                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/sellers/1?tab=reviews"));
    }

    // Test successfully submitting a review
    @Test
    void testSubmitReviewSuccess() throws Exception {

        Account reviewer = createAccount(2, "Bob");
        Account seller = createAccount(1, "Alice");

        MockHttpSession session = new MockHttpSession();
        session.setAttribute("session_account", reviewer);

        when(accountRepository.findById(1))
                .thenReturn(Optional.of(seller));

        when(reviewRepository.existsByRaterAndSeller(reviewer, seller))
                .thenReturn(false);

        mockMvc.perform(post("/sellers/1/reviews")
                .session(session)
                .param("rating", "5")
                .param("comment", "Great seller!"))

                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/sellers/1?tab=reviews"));

        ArgumentCaptor<Review> reviewCaptor =
                ArgumentCaptor.forClass(Review.class);

        verify(reviewRepository).save(reviewCaptor.capture());

        Review savedReview = reviewCaptor.getValue();

        org.junit.jupiter.api.Assertions.assertEquals(
                5, savedReview.getRating());

        org.junit.jupiter.api.Assertions.assertEquals(
                "Great seller!", savedReview.getComment());

        org.junit.jupiter.api.Assertions.assertEquals(
                reviewer, savedReview.getRater());

        org.junit.jupiter.api.Assertions.assertEquals(
                seller, savedReview.getSeller());
    }

    // Test preventing users from reviewing themselves
    @Test
    void testSubmitReviewSelf() throws Exception {

        Account seller = createAccount(1, "Alice");

        MockHttpSession session = new MockHttpSession();
        session.setAttribute("session_account", seller);

        when(accountRepository.findById(1))
                .thenReturn(Optional.of(seller));

        mockMvc.perform(post("/sellers/1/reviews")
                .session(session)
                .param("rating", "5")
                .param("comment", "My own review"))

                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/sellers/1?tab=reviews"));

        org.mockito.Mockito.verifyNoInteractions(reviewRepository);
    }

    // Test preventing duplicate reviews
    @Test
    void testSubmitReviewDuplicate() throws Exception {

        Account reviewer = createAccount(2, "Bob");
        Account seller = createAccount(1, "Alice");

        MockHttpSession session = new MockHttpSession();
        session.setAttribute("session_account", reviewer);

        when(accountRepository.findById(1))
                .thenReturn(Optional.of(seller));

        when(reviewRepository.existsByRaterAndSeller(reviewer, seller))
                .thenReturn(true);

        mockMvc.perform(post("/sellers/1/reviews")
                .session(session)
                .param("rating", "5")
                .param("comment", "Great seller!"))

                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/sellers/1?tab=reviews"));

        verify(reviewRepository)
                .existsByRaterAndSeller(reviewer, seller);

        verify(reviewRepository, org.mockito.Mockito.never())
                .save(org.mockito.ArgumentMatchers.any(Review.class));
    }
}
