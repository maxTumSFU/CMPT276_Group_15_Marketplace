
package com.marketplace.sfu_marketplace.controllers;

import com.marketplace.sfu_marketplace.models.Account;
import com.marketplace.sfu_marketplace.models.AccountRole;
import com.marketplace.sfu_marketplace.models.Listing;
import com.marketplace.sfu_marketplace.repositories.AccountRepository;
import com.marketplace.sfu_marketplace.repositories.ListingRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class MyListingsControllerTest {

    private MockMvc mockMvc;
    private AccountRepository accountRepository;
    private ListingRepository listingRepository;

    @BeforeEach
    void setUp() {
        accountRepository = mock(AccountRepository.class);
        listingRepository = mock(ListingRepository.class);

        mockMvc = MockMvcBuilders
        .standaloneSetup(
                new AccountController(accountRepository, listingRepository))
        .setViewResolvers((viewName, locale) -> {
            if (viewName.startsWith("redirect:")) {
                return new org.springframework.web.servlet.view.RedirectView(
                        viewName.substring("redirect:".length()));
            }

            return (model, request, response) -> {};
        })
        .build();
    }

    private Account createAccount(int id) {
        return new Account(
                id,
                "student" + id,
                "student" + id + "@sfu.ca",
                "password",
                AccountRole.USER
        );
    }

    private MockHttpSession sessionFor(Account account) {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("session_account", account);
        return session;
    }

    @Test
    void loggedInUserCanViewOwnListings() throws Exception {
        Account account = createAccount(1);
        account.addListingId(10);
        account.addListingId(11);

        Listing listing1 = new Listing();
        listing1.setListingId(10);

        Listing listing2 = new Listing();
        listing2.setListingId(11);

        when(accountRepository.findById(1))
                .thenReturn(Optional.of(account));

        when(listingRepository.findByListingIdIn(List.of(10, 11)))
                .thenReturn(List.of(listing1, listing2));

        mockMvc.perform(get("/my-listings")
                        .session(sessionFor(account)))
                .andExpect(status().isOk())
                .andExpect(view().name("my-listings"))
                .andExpect(model().attribute("account", account))
                .andExpect(model().attribute(
                        "listings", List.of(listing1, listing2)));

        verify(accountRepository).findById(1);
        verify(listingRepository).findByListingIdIn(List.of(10, 11));
    }

    @Test
    void userWithNoListingsSeesEmptyList() throws Exception {
        Account account = createAccount(1);

        when(accountRepository.findById(1))
                .thenReturn(Optional.of(account));

        mockMvc.perform(get("/my-listings")
                        .session(sessionFor(account)))
                .andExpect(status().isOk())
                .andExpect(view().name("my-listings"))
                .andExpect(model().attribute("listings", List.of()));

        verify(accountRepository).findById(1);
        verifyNoInteractions(listingRepository);
    }

    @Test
    void loggedOutUserCannotViewMyListings() throws Exception {
        mockMvc.perform(get("/my-listings"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        verifyNoInteractions(accountRepository);
        verifyNoInteractions(listingRepository);
    }

    @Test
    void missingDatabaseAccountIsRedirectedToLogin() throws Exception {
        Account sessionAccount = createAccount(1);

        when(accountRepository.findById(1))
                .thenReturn(Optional.empty());

        mockMvc.perform(get("/my-listings")
                        .session(sessionFor(sessionAccount)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        verify(accountRepository).findById(1);
        verifyNoInteractions(listingRepository);
    }
}
