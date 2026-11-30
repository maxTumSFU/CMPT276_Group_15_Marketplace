package com.marketplace.sfu_marketplace.controllers;

import com.marketplace.sfu_marketplace.models.Account;
import com.marketplace.sfu_marketplace.models.Listing;
import com.marketplace.sfu_marketplace.repositories.AccountRepository;
import com.marketplace.sfu_marketplace.repositories.ListingRepository;
import org.springframework.web.servlet.view.RedirectView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class FavouritesControllerTest {

    private MockMvc mockMvc;
    private AccountRepository accountRepository;
    private ListingRepository listingRepository;

  @BeforeEach
        void setUp() {
    accountRepository = mock(AccountRepository.class);
    listingRepository = mock(ListingRepository.class);

    mockMvc = MockMvcBuilders
            .standaloneSetup(new FavouritesController(accountRepository, listingRepository))
            .setViewResolvers((viewName, locale) -> {
                if (viewName.startsWith("redirect:")) {
                    return new RedirectView(viewName.substring("redirect:".length()));
                }

                return (model, request, response) -> {};
            })
            .build();
}

    private Account createAccount(int id) {
        Account account = new Account();
        account.setAccountId(id);
        account.setUsername("student" + id);
        account.setEmail("student" + id + "@example.com");
        return account;
    }

    private Listing createListing(int id) {
        Listing listing = new Listing();
        listing.setListingId(id);
        listing.setTitle("Listing " + id);
        return listing;
    }

    private MockHttpSession sessionFor(Account account) {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("session_account", account);
        return session;
    }

    // VIEWING FAVOURITES

   // TC-13.1: Save a listing, check its saved state, then unsave it.
@Test
void saveAndRemoveFavourite() throws Exception {

    // Arrange: create a buyer and a listing.
    Account buyer = createAccount(1);
    Listing listing = createListing(10);
    MockHttpSession session = sessionFor(buyer);

    when(accountRepository.findById(1))
            .thenReturn(Optional.of(buyer));

    when(listingRepository.findById(10))
            .thenReturn(Optional.of(listing));

    // Act: save the listing.
    mockMvc.perform(post("/favourites/10/state")
                    .session(session)
                    .param("saved", "true"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.saved").value(true))
            .andExpect(header().doesNotExist("Location"));

    // Assert: the listing was added and saving was requested.
    assertTrue(buyer.getFavourites().contains(listing));
    verify(accountRepository).save(buyer);

    // Act: request the favourites page.
    mockMvc.perform(get("/favourites").session(session))
            .andExpect(status().isOk())
            .andExpect(model().attribute("listings", List.of(listing)));

    // Act: remove the listing.
    mockMvc.perform(post("/favourites/10/state")
                    .session(session)
                    .param("saved", "false"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.saved").value(false))
            .andExpect(header().doesNotExist("Location"));

    // Assert: the listing is no longer saved.
    assertFalse(buyer.getFavourites().contains(listing));
    verify(accountRepository, times(2)).save(buyer);
}


// TC-13.2: Prevent duplicate favourites and reject logged-out saves.
@Test
void preventDuplicateAndLoggedOutSaves() throws Exception {

    Account buyer = createAccount(1);
    Listing listing = createListing(10);
    MockHttpSession session = sessionFor(buyer);

    when(accountRepository.findById(1))
            .thenReturn(Optional.of(buyer));

    when(listingRepository.findById(10))
            .thenReturn(Optional.of(listing));

    // Send the same save request twice.
    for (int attempt = 0; attempt < 2; attempt++) {
        mockMvc.perform(post("/favourites/10/state")
                        .session(session)
                        .param("saved", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saved").value(true));
    }

    // The listing should still appear only once.
    assertEquals(1, buyer.getFavourites().size());
    assertTrue(buyer.getFavourites().contains(listing));

    // No session means this request is from a logged-out user.
    mockMvc.perform(post("/favourites/10/state")
                    .param("saved", "true"))
            .andExpect(status().isUnauthorized());

    // Only the two logged-in requests reached the repositories.
    verify(accountRepository, times(2)).findById(1);
    verify(listingRepository, times(2)).findById(10);
    verify(accountRepository, times(2)).save(buyer);
}


// TC-14.1: Show only the current user's favourites.
@Test
void showOnlyCurrentUsersFavourites() throws Exception {

    Account buyer = createAccount(1);
    Listing savedListing = createListing(10);
    buyer.addFavourite(savedListing);

    Account anotherBuyer = createAccount(2);
    Listing anotherListing = createListing(20);
    anotherBuyer.addFavourite(anotherListing);

    when(accountRepository.findById(1))
            .thenReturn(Optional.of(buyer));

    // The URL parameter must not override the logged-in account.
    mockMvc.perform(get("/favourites")
                    .session(sessionFor(buyer))
                    .param("accountId", "2"))
            .andExpect(status().isOk())
            .andExpect(view().name("favourites"))
            .andExpect(model().attribute(
                    "listings", List.of(savedListing)
            ));

    verify(accountRepository).findById(1);
    verify(accountRepository, never()).findById(2);
}


// TC-14.2: Handle an empty favourites list and logged-out access.
@Test
void handleEmptyFavouritesAndLoggedOutAccess() throws Exception {

    Account buyer = createAccount(1);

    when(accountRepository.findById(1))
            .thenReturn(Optional.of(buyer));

    // A logged-in buyer with no favourites gets an empty list.
    mockMvc.perform(get("/favourites")
                    .session(sessionFor(buyer)))
            .andExpect(status().isOk())
            .andExpect(view().name("favourites"))
            .andExpect(model().attribute("listings", List.of()));

    // A logged-out visitor is redirected to login.
    mockMvc.perform(get("/favourites"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/login"));

    // Only the logged-in request looked up an account.
    verify(accountRepository, times(1)).findById(1);
    verifyNoInteractions(listingRepository);
}
}