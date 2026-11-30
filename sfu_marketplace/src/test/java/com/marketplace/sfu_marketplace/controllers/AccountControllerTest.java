package com.marketplace.sfu_marketplace.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;

import org.springframework.web.servlet.view.RedirectView;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import com.marketplace.sfu_marketplace.models.Account;
import com.marketplace.sfu_marketplace.models.AccountRole;
import com.marketplace.sfu_marketplace.repositories.AccountRepository;
import com.marketplace.sfu_marketplace.repositories.ListingRepository;

public class AccountControllerTest {
    
    private MockMvc mockMvc;
        

    @Mock
        private ListingRepository listingRepository;
        @Mock
    private AccountRepository accountRepository;

    //fix to let it understand redirections better
    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        mockMvc = MockMvcBuilders
                .standaloneSetup(new AccountController(accountRepository, listingRepository))
                .setViewResolvers((viewName, locale) -> {
                    if (viewName.startsWith("redirect:")) {
                        return new RedirectView(
                                viewName.substring("redirect:".length())
                        );
                    }

                    return (model, request, response) -> {};})
                .build();
    }

    @Test
    void testLoginSuccess() throws Exception {

        String hashedPassword =
                new BCryptPasswordEncoder().encode("secret");

        Account account = new Account(
                1,
                "Alice",
                "alice@example.com",
                hashedPassword,
                AccountRole.USER
        );

        when(accountRepository.findByEmail("alice@example.com"))
                .thenReturn(List.of(account));

        mockMvc.perform(post("/login")
                .param("email", "alice@example.com")
                .param("password", "secret"))

                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/listings"))
                .andExpect(request().sessionAttribute("session_account", account));

        verify(accountRepository).findByEmail("alice@example.com");
    }


    @Test
    void testLoginWrongPassword() throws Exception {

        String hashedPassword =
                new BCryptPasswordEncoder().encode("secret");

        Account account = new Account(
                1,
                "Alice",
                "alice@example.com",
                hashedPassword,
                AccountRole.USER
        );

        when(accountRepository.findByEmail("alice@example.com"))
                .thenReturn(List.of(account));

        mockMvc.perform(post("/login")
                .param("email", "alice@example.com")
                .param("password", "wrong"))

                .andExpect(status().isOk())
                .andExpect(view().name("login"))
                .andExpect(model().attribute("error","Incorrect password."))
                .andExpect(request().sessionAttributeDoesNotExist("session_account"));
    }

    @Test
    void testLoginUnknownEmail() throws Exception {

        when(accountRepository.findByEmail("unknown@example.com"))
                .thenReturn(List.of());

        mockMvc.perform(post("/login")
                .param("email", "unknown@example.com")
                .param("password", "secret"))

                .andExpect(status().isOk())
                .andExpect(view().name("login"))
                .andExpect(model().attribute("error","Email not found."))
                .andExpect(request().sessionAttributeDoesNotExist("session_account"));

        verify(accountRepository)
                .findByEmail("unknown@example.com");
    }

    @Test
    void testGetLoginWhenLoggedOut() throws Exception {

        mockMvc.perform(get("/login"))

                .andExpect(status().isOk())
                .andExpect(view().name("login"));
    }

    @Test
    void testGetLoginWhenLoggedIn() throws Exception {

        Account account = new Account(
                1,
                "Alice",
                "alice@example.com",
                "hashedPassword",
                AccountRole.USER
        );

        MockHttpSession session = new MockHttpSession();
        session.setAttribute("session_account", account);

        mockMvc.perform(get("/login")
                .session(session))

                .andExpect(status().isOk())
                .andExpect(view().name("account"))
                .andExpect(model().attribute("account", account))
                .andExpect(header().string("Cache-Control","no-cache, no-store, must-revalidate"));
    }


    @Test
    void testAccountPageWhenLoggedOut() throws Exception {

        mockMvc.perform(get("/account"))

                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void testAccountPageWhenLoggedIn() throws Exception {

        Account account = new Account(
                1,
                "Alice",
                "alice@example.com",
                "hashedPassword",
                AccountRole.USER
        );

        MockHttpSession session = new MockHttpSession();
        session.setAttribute("session_account", account);

        mockMvc.perform(get("/account")
                .session(session))

                .andExpect(status().isOk())
                .andExpect(view().name("account"))
                .andExpect(model().attribute("account", account));
    }


    @Test
    void testLogout() throws Exception {

        Account account = new Account(
                1,
                "Alice",
                "alice@example.com",
                "hashedPassword",
                AccountRole.USER
        );

        MockHttpSession session = new MockHttpSession();
        session.setAttribute("session_account", account);

        mockMvc.perform(post("/logout")
                .session(session))

                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        assertTrue(session.isInvalid());
    }

    @Test
    void testRegisterAccount() throws Exception {

        when(accountRepository.findByEmail("alice@example.com"))
                .thenReturn(List.of());

        mockMvc.perform(post("/register")
                .param("username", "Alice")
                .param("email", "alice@sfu.ca")
                .param("password", "secret"))

                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        ArgumentCaptor<Account> accountCaptor = ArgumentCaptor.forClass(Account.class);

        verify(accountRepository).save(accountCaptor.capture());

        Account savedAccount = accountCaptor.getValue();

        assertEquals("Alice", savedAccount.getUsername());
        assertEquals("alice@sfu.ca", savedAccount.getEmail());

        assertNotEquals("secret",savedAccount.getPassword());

        assertTrue(new BCryptPasswordEncoder().matches("secret", savedAccount.getPassword()));

        assertEquals(AccountRole.USER, savedAccount.getRole());
    }


    @Test
    void testGetRegisterWhenLoggedIn() throws Exception {

        Account account = new Account(
                1,
                "Alice",
                "alice@sfu.ca",
                "hashedPassword",
                AccountRole.USER
        );

        MockHttpSession session = new MockHttpSession();
        session.setAttribute("session_account", account);

        mockMvc.perform(get("/register")
                .session(session))

                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/account"));
    }


    @Test
        void testRegisterRejectsNonSfuEmail() throws Exception {

        mockMvc.perform(post("/register")
                .param("username", "testuser")
                .param("email", "test@gmail.com")
                .param("password", "password123"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"));

        verify(accountRepository, never()).save(any(Account.class));
        }
}
