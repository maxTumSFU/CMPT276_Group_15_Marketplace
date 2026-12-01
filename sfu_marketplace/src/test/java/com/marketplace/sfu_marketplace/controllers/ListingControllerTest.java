package com.marketplace.sfu_marketplace.controllers;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertEquals;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.cloudinary.Cloudinary;

import com.marketplace.sfu_marketplace.models.Account;
import com.marketplace.sfu_marketplace.models.AccountRole;
import com.marketplace.sfu_marketplace.models.Listing;

import com.marketplace.sfu_marketplace.repositories.AccountRepository;
import com.marketplace.sfu_marketplace.repositories.ListingRepository;
import com.marketplace.sfu_marketplace.repositories.ListingPhotoRepository;
import com.marketplace.sfu_marketplace.repositories.MessageRepository;
import com.marketplace.sfu_marketplace.models.ListingStatus;
import com.marketplace.sfu_marketplace.models.Categories;
import com.marketplace.sfu_marketplace.models.ItemCondition;

import com.marketplace.sfu_marketplace.services.GoogleMapsService;


public class ListingControllerTest {
    private MockMvc mockMvc;

    @Mock
    private ListingRepository listingRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private ListingPhotoRepository listingPhotoRepository;

    @Mock
    private MessageRepository messageRepository;

    @Mock
    private GoogleMapsService googleMapsService;

    @Mock
    private Cloudinary cloudinary;


    @BeforeEach
    void setUp() {

        MockitoAnnotations.openMocks(this);

        ListingController listingController =
                new ListingController(
                        listingRepository,
                        accountRepository,
                        listingPhotoRepository,
                        messageRepository,
                        googleMapsService,
                        cloudinary
                );

        mockMvc = MockMvcBuilders.standaloneSetup(listingController).build();
    }

    @Test
    void testAdminCanDeleteAnotherUsersListing() throws Exception {

        int listingId = 10;

        Account admin = new Account(
                1,
                "admin",
                "admin@example.com",
                "hashedPassword",
                AccountRole.ADMIN
        );

        Account owner = new Account(
                2,
                "Alice",
                "alice@example.com",
                "hashedPassword",
                AccountRole.USER
        );

        owner.addListingId(listingId);

        Listing listing = new Listing();
        listing.setListingId(listingId);
        listing.setSeller(owner);

        when(accountRepository.findById(1))
                .thenReturn(Optional.of(admin));

        when(listingRepository.findById(listingId))
                .thenReturn(Optional.of(listing));

        when(accountRepository.findAll())
                .thenReturn(List.of(owner));

        MockHttpSession session = new MockHttpSession();
        session.setAttribute("session_account", admin);

        mockMvc.perform(post("/listings/{id}/delete", listingId)
                .session(session))

                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/listings"));

        assertFalse(owner.getListingIds().contains(listingId));

        verify(accountRepository).flush();
        verify(messageRepository).deleteByListing_ListingId(listingId);
        verify(listingRepository).delete(listing);
    }


    @Test
    void testOwnerCanDeleteOwnListing() throws Exception {

        int listingId = 20;

        Account owner = new Account(
                2,
                "Alice",
                "alice@example.com",
                "hashedPassword",
                AccountRole.USER
        );

        owner.addListingId(listingId);

        Listing listing = new Listing();
        listing.setListingId(listingId);
        listing.setSeller(owner);

        when(accountRepository.findById(2))
                .thenReturn(Optional.of(owner));

        when(listingRepository.findById(listingId))
                .thenReturn(Optional.of(listing));

        when(accountRepository.findAll())
                .thenReturn(List.of(owner));

        MockHttpSession session = new MockHttpSession();
        session.setAttribute("session_account", owner);

        mockMvc.perform(post("/listings/{id}/delete", listingId)
                .session(session))

                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/listings"));

        assertFalse(owner.getListingIds().contains(listingId));

        verify(accountRepository).flush();
        verify(messageRepository).deleteByListing_ListingId(listingId);
        verify(listingRepository).delete(listing);
    }

    @Test
    void testRegularUserCannotDeleteAnotherUsersListing() throws Exception {

        int listingId = 30;

        Account user = new Account(
                2,
                "Alice",
                "alice@example.com",
                "hashedPassword",
                AccountRole.USER
        );

        Account owner = new Account(
                3,
                "Bob",
                "bob@example.com",
                "hashedPassword",
                AccountRole.USER
        );

        owner.addListingId(listingId);

        Listing listing = new Listing();
        listing.setListingId(listingId);
        listing.setSeller(owner);

        when(accountRepository.findById(2))
                .thenReturn(Optional.of(user));

        when(listingRepository.findById(listingId))
                .thenReturn(Optional.of(listing));

        MockHttpSession session = new MockHttpSession();
        session.setAttribute("session_account", user);

        mockMvc.perform(post("/listings/{id}/delete", listingId)
                .session(session))

                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/listings"));

        verify(messageRepository, never()).deleteByListing_ListingId(listingId);
        verify(listingRepository, never()).delete(listing);
        verify(accountRepository, never()).save(owner);
    }

    @Test
void testOwnerCanMarkListingAsSold() throws Exception {

    int listingId = 40;

    Account owner = new Account(
            2,
            "Alice",
            "alice@example.com",
            "hashedPassword",
            AccountRole.USER
    );

    owner.addListingId(listingId);

    Listing listing = new Listing();
    listing.setListingId(listingId);
    listing.setSeller(owner);
    listing.setStatus(ListingStatus.AVAILABLE);

    when(accountRepository.findById(2))
            .thenReturn(Optional.of(owner));

    when(listingRepository.findById(listingId))
            .thenReturn(Optional.of(listing));

    MockHttpSession session = new MockHttpSession();
    session.setAttribute("session_account", owner);

    mockMvc.perform(post("/listings/{id}/status", listingId)
            .session(session))

            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/my-listings"));

    assertEquals(ListingStatus.SOLD, listing.getStatus());
    verify(listingRepository).save(listing);
}

@Test
void testOwnerCanMarkListingAsAvailable() throws Exception {

    int listingId = 50;

    Account owner = new Account(
            2,
            "Alice",
            "alice@example.com",
            "hashedPassword",
            AccountRole.USER
    );

    owner.addListingId(listingId);

    Listing listing = new Listing();
    listing.setListingId(listingId);
    listing.setSeller(owner);
    listing.setStatus(ListingStatus.SOLD);

    when(accountRepository.findById(2))
            .thenReturn(Optional.of(owner));

    when(listingRepository.findById(listingId))
            .thenReturn(Optional.of(listing));

    MockHttpSession session = new MockHttpSession();
    session.setAttribute("session_account", owner);

    mockMvc.perform(post("/listings/{id}/status", listingId)
            .session(session))

            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/my-listings"));

    assertEquals(ListingStatus.AVAILABLE, listing.getStatus());
    verify(listingRepository).save(listing);
}
@Test
void testRegularUserCannotChangeAnotherUsersListingStatus() throws Exception {

    int listingId = 60;

    Account user = new Account(
            2,
            "Alice",
            "alice@example.com",
            "hashedPassword",
            AccountRole.USER
    );

    Account owner = new Account(
            3,
            "Bob",
            "bob@example.com",
            "hashedPassword",
            AccountRole.USER
    );

    owner.addListingId(listingId);

    Listing listing = new Listing();
    listing.setListingId(listingId);
    listing.setSeller(owner);
    listing.setStatus(ListingStatus.AVAILABLE);

    when(accountRepository.findById(2))
            .thenReturn(Optional.of(user));

    when(listingRepository.findById(listingId))
            .thenReturn(Optional.of(listing));

    MockHttpSession session = new MockHttpSession();
    session.setAttribute("session_account", user);

    mockMvc.perform(post("/listings/{id}/status", listingId)
            .session(session))

            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/listings"));

    assertEquals(ListingStatus.AVAILABLE, listing.getStatus());
    verify(listingRepository, never()).save(listing);
}
@Test
void testOwnerCanOpenEditListingPage() throws Exception {

    int listingId = 70;

    Account owner = new Account(
            2,
            "Alice",
            "alice@example.com",
            "hashedPassword",
            AccountRole.USER
    );

    owner.addListingId(listingId);

    Listing listing = new Listing();
    listing.setListingId(listingId);
    listing.setSeller(owner);

    when(accountRepository.findById(2))
            .thenReturn(Optional.of(owner));

    when(listingRepository.findById(listingId))
            .thenReturn(Optional.of(listing));

    when(listingPhotoRepository.findByListingOrderByPhotoIdAsc(listing))
            .thenReturn(List.of());

    MockHttpSession session = new MockHttpSession();
    session.setAttribute("session_account", owner);

    mockMvc.perform(get("/listings/{id}/edit", listingId)
            .session(session))

            .andExpect(status().isOk())
            .andExpect(view().name("edit-listing"))
            .andExpect(model().attributeExists("listing"))
            .andExpect(model().attributeExists("existingPhotos"));
}
@Test
void testRegularUserCannotOpenAnotherUsersEditListingPage() throws Exception {

    int listingId = 80;

    Account user = new Account(
            2,
            "Alice",
            "alice@example.com",
            "hashedPassword",
            AccountRole.USER
    );

    Account owner = new Account(
            3,
            "Bob",
            "bob@example.com",
            "hashedPassword",
            AccountRole.USER
    );

    owner.addListingId(listingId);

    Listing listing = new Listing();
    listing.setListingId(listingId);
    listing.setSeller(owner);

    when(accountRepository.findById(2))
            .thenReturn(Optional.of(user));

    when(listingRepository.findById(listingId))
            .thenReturn(Optional.of(listing));

    MockHttpSession session = new MockHttpSession();
    session.setAttribute("session_account", user);

    mockMvc.perform(get("/listings/{id}/edit", listingId)
            .session(session))

            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/listings"));
}
@Test
void testOwnerCanEditAllListingDetails() throws Exception {

    int listingId = 90;

    Account owner = new Account(
            2,
            "Alice",
            "alice@example.com",
            "hashedPassword",
            AccountRole.USER
    );

    owner.addListingId(listingId);

    Listing listing = new Listing();
    listing.setListingId(listingId);
    listing.setSeller(owner);
    listing.setTitle("Old Title");
    listing.setDescription("Old Description");
    listing.setPrice(10.0);
    listing.setCondition(ItemCondition.NEW);
    listing.setLocation("Vancouver, BC");
    listing.setCategory(Categories.BOOKS_COMICS);

    when(accountRepository.findById(2))
            .thenReturn(Optional.of(owner));

    when(listingRepository.findById(listingId))
            .thenReturn(Optional.of(listing));

    when(listingPhotoRepository.findByListingOrderByPhotoIdAsc(listing))
            .thenReturn(List.of());

    when(googleMapsService.geocodeAddress("Burnaby, BC"))
            .thenReturn(new double[]{49.28, -122.91});

    MockHttpSession session = new MockHttpSession();
    session.setAttribute("session_account", owner);

    mockMvc.perform(post("/listings/{id}/edit", listingId)
            .session(session)
            .param("title", "New Title")
            .param("description", "Updated Description")
            .param("price", "25.50")
            .param("condition", "USED")
            .param("location", "Burnaby, BC")
            .param("category", "ELECTRONICS"))

            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/listings/" + listingId));

    assertEquals("New Title", listing.getTitle());
    assertEquals("Updated Description", listing.getDescription());
    assertEquals(25.50, listing.getPrice(), 0.001);
    assertEquals(ItemCondition.USED, listing.getCondition());
    assertEquals("Burnaby, BC", listing.getLocation());
    assertEquals(Categories.ELECTRONICS, listing.getCategory());

    assertEquals(49.28, listing.getLatitude(), 0.001);
    assertEquals(-122.91, listing.getLongitude(), 0.001);

    verify(listingRepository).save(listing);
}
@Test
void testRegularUserCannotEditAnotherUsersListing() throws Exception {

    int listingId = 100;

    Account user = new Account(
            2,
            "Alice",
            "alice@example.com",
            "hashedPassword",
            AccountRole.USER
    );

    Account owner = new Account(
            3,
            "Bob",
            "bob@example.com",
            "hashedPassword",
            AccountRole.USER
    );

    owner.addListingId(listingId);

    Listing listing = new Listing();
    listing.setListingId(listingId);
    listing.setSeller(owner);
    listing.setTitle("Original Title");

    when(accountRepository.findById(2))
            .thenReturn(Optional.of(user));

    when(listingRepository.findById(listingId))
            .thenReturn(Optional.of(listing));

    MockHttpSession session = new MockHttpSession();
    session.setAttribute("session_account", user);

    mockMvc.perform(post("/listings/{id}/edit", listingId)
            .session(session)
            .param("title", "Changed Title")
            .param("description", "Changed Description")
            .param("price", "50")
            .param("condition", "USED")
            .param("location", "Burnaby, BC")
            .param("category", "ELECTRONICS"))

            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/listings"));

    assertEquals("Original Title", listing.getTitle());
    verify(listingRepository, never()).save(listing);
}
}
