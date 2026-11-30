package com.marketplace.sfu_marketplace.controllers;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;

import org.springframework.web.servlet.view.RedirectView;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.marketplace.sfu_marketplace.models.Account;
import com.marketplace.sfu_marketplace.models.AccountRole;
import com.marketplace.sfu_marketplace.repositories.AccountRepository;
import com.marketplace.sfu_marketplace.repositories.ListingRepository;

public class AdminControllerTest {
    
    private MockMvc mockMvc;

    @Mock
    private AccountRepository accountRepository;
        @Mock
        private ListingRepository listingRepository;
    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        mockMvc = MockMvcBuilders
                .standaloneSetup(new AdminController(accountRepository, listingRepository))
                .setViewResolvers((viewName, locale) -> {
                    if (viewName.startsWith("redirect:")) {
                        return new RedirectView(
                                viewName.substring("redirect:".length())
                        );
                    }

                    return (model, request, response) -> {};
                })
                .build();
    }

    @Test
    void testAdminCanViewAllAccounts() throws Exception {

        Account admin = new Account(
                1,
                "admin",
                "admin@example.com",
                "hashedPassword",
                AccountRole.ADMIN
        );

        Account user = new Account(
                2,
                "Alice",
                "alice@example.com",
                "hashedPassword",
                AccountRole.USER
        );

        List<Account> accounts = List.of(admin, user);

        when(accountRepository.findByEmail("admin@example.com"))
                .thenReturn(List.of(admin));

        when(accountRepository.findAll())
                .thenReturn(accounts);

        MockHttpSession session = new MockHttpSession();
        session.setAttribute("session_account", admin);

        mockMvc.perform(get("/admin")
                .session(session))

                .andExpect(status().isOk())
                .andExpect(view().name("admin"))
                .andExpect(model().attribute("accounts",accounts));

        verify(accountRepository).findByEmail("admin@example.com");

        verify(accountRepository).findAll();
    }

    @Test
    void testRegularUserCannotViewAdminPage() throws Exception {

        Account user = new Account(
                2,
                "Alice",
                "alice@example.com",
                "hashedPassword",
                AccountRole.USER
        );

        when(accountRepository.findByEmail("alice@example.com"))
                .thenReturn(List.of(user));

        MockHttpSession session = new MockHttpSession();
        session.setAttribute("session_account", user);

        mockMvc.perform(get("/admin")
                .session(session))

                .andExpect(status().isForbidden());

        verify(accountRepository).findByEmail("alice@example.com");

        verify(accountRepository, never()).findAll();
    }

    @Test
    void testLoggedOutUserCannotViewAdminPage() throws Exception {

        mockMvc.perform(get("/admin"))

                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        verify(accountRepository, never()).findAll();
    }



}
