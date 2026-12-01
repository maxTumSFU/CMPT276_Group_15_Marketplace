package com.marketplace.sfu_marketplace.controllers;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.marketplace.sfu_marketplace.models.Categories;
import com.marketplace.sfu_marketplace.models.Listing;
import com.marketplace.sfu_marketplace.models.ListingStatus;
import com.marketplace.sfu_marketplace.repositories.AccountRepository;
import com.marketplace.sfu_marketplace.repositories.ListingRepository;
import com.marketplace.sfu_marketplace.repositories.ReviewRepository;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;

class ListingBrowseControllerTest {

    private ListingRepository repository;
    private MockMvc mockMvc;

   @BeforeEach
void setUp() {
    repository = mock(ListingRepository.class);
    AccountRepository accountRepository = mock(AccountRepository.class);
    ReviewRepository reviewRepository = mock(ReviewRepository.class);

    ListingBrowseController controller =
            new ListingBrowseController(
                    repository,
                    accountRepository,
                    reviewRepository
            );

    mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
}

    @Test
    void searchForBikeShowsMountainBike() throws Exception {
        // Arrange
        Listing bike = new Listing();
        bike.setTitle("Mountain Bike");
        List<Listing> expectedListings = List.of(bike);

        when(repository.findByStatusAndTitleContainingIgnoreCase(
                ListingStatus.AVAILABLE, "bike"))
                .thenReturn(expectedListings);

        // Act and assert
        mockMvc.perform(get("/listings").param("q", "bike"))
                .andExpect(model().attribute("listings", expectedListings));
    }

    @Test
    void applyingTwoCategoryFiltersShowsMatchingListings() throws Exception {
        // Arrange
        Categories firstCategory = Categories.values()[0];
        Categories secondCategory = Categories.values()[1];
        List<Categories> selectedCategories = List.of(firstCategory, secondCategory);

        Listing firstListing = new Listing();
        firstListing.setCategory(firstCategory);

        Listing secondListing = new Listing();
        secondListing.setCategory(secondCategory);

        List<Listing> expectedListings = List.of(firstListing, secondListing);

        when(repository.findByStatusAndCategoryIn(
                ListingStatus.AVAILABLE, selectedCategories))
                .thenReturn(expectedListings);

        // Act and assert
        mockMvc.perform(get("/listings")
                        .param("categories", firstCategory.name(), secondCategory.name()))
                .andExpect(model().attribute("listings", expectedListings));
    }
}
