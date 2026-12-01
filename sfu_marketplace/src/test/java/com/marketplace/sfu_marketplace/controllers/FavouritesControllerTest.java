package com.marketplace.sfu_marketplace.controllers;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.marketplace.sfu_marketplace.models.Account;
import com.marketplace.sfu_marketplace.models.Listing;
import com.marketplace.sfu_marketplace.repositories.AccountRepository;
import com.marketplace.sfu_marketplace.repositories.ListingRepository;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;

class FavouritesControllerTest {

    private AccountRepository accountRepository;
    private ListingRepository listingRepository;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        accountRepository = mock(AccountRepository.class);
        listingRepository = mock(ListingRepository.class);

        FavouritesController controller =
                new FavouritesController(accountRepository, listingRepository);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void loggedInUserCanAddFavourite() throws Exception {
        // Arrange
        Account account = new Account();
        Listing bike = new Listing();
        int listingId = 7;
        bike.setListingId(listingId);

        when(accountRepository.findById(account.getAccountId()))
                .thenReturn(Optional.of(account));
        when(listingRepository.findById(listingId))
                .thenReturn(Optional.of(bike));

        // Act
        mockMvc.perform(post("/favourites/add/{listingId}", listingId)
                .sessionAttr("session_account", account));

        // Assert
        assertTrue(account.getFavourites().contains(bike));
        verify(accountRepository).save(account);
    }

    @Test
    void loggedInUserCanRemoveFavourite() throws Exception {
        // Arrange
        Account account = new Account();
        Listing bike = new Listing();
        int listingId = 7;
        bike.setListingId(listingId);
        account.addFavourite(bike);

        when(accountRepository.findById(account.getAccountId()))
                .thenReturn(Optional.of(account));
        when(listingRepository.findById(listingId))
                .thenReturn(Optional.of(bike));

        // Act
        mockMvc.perform(post("/favourites/remove/{listingId}", listingId)
                .sessionAttr("session_account", account));

        // Assert
        assertFalse(account.getFavourites().contains(bike));
        verify(accountRepository).save(account);
    }

    @Test
    void guestCannotAddFavourite() throws Exception {
        mockMvc.perform(post("/favourites/add/{listingId}", 7))
                .andExpect(redirectedUrl("/login"));

        verifyNoInteractions(accountRepository, listingRepository);
    }

    @Test
    void guestCannotRemoveFavourite() throws Exception {
        mockMvc.perform(post("/favourites/remove/{listingId}", 7))
                .andExpect(redirectedUrl("/login"));

        verifyNoInteractions(accountRepository, listingRepository);
    }
}