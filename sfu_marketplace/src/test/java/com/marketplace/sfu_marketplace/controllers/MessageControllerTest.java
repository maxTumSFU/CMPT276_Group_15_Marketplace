
package com.marketplace.sfu_marketplace.controllers;

import com.marketplace.sfu_marketplace.models.Account;
import com.marketplace.sfu_marketplace.models.AccountRole;
import com.marketplace.sfu_marketplace.models.Listing;
import com.marketplace.sfu_marketplace.models.ListingStatus;
import com.marketplace.sfu_marketplace.models.Message;
import com.marketplace.sfu_marketplace.repositories.AccountRepository;
import com.marketplace.sfu_marketplace.repositories.ListingRepository;
import com.marketplace.sfu_marketplace.repositories.MessageRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class MessageControllerTest {

    private MockMvc mockMvc;
    private MessageRepository messageRepository;
    private AccountRepository accountRepository;
    private ListingRepository listingRepository;

    private Account buyer;
    private Account seller;
    private Account outsider;
    private Listing listing;

    @BeforeEach
    void setUp() {
        messageRepository = mock(MessageRepository.class);
        accountRepository = mock(AccountRepository.class);
        listingRepository = mock(ListingRepository.class);

        mockMvc = MockMvcBuilders
        .standaloneSetup(new MessageController(
                messageRepository,
                accountRepository,
                listingRepository))
        .setViewResolvers((viewName, locale) -> {
            if (viewName.startsWith("redirect:")) {
                return new org.springframework.web.servlet.view.RedirectView(
                        viewName.substring("redirect:".length()));
            }

            return (model, request, response) -> {};
        })
        .build();

        buyer = createAccount(1);
        seller = createAccount(2);
        outsider = createAccount(3);

        listing = new Listing();
        listing.setListingId(10);
        listing.setSeller(seller);
        listing.setStatus(ListingStatus.AVAILABLE);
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

    private Message createMessage(Account sender, Account receiver) {
        Message message = new Message();
        message.setSender(sender);
        message.setReceiver(receiver);
        message.setListing(listing);
        message.setContent("Hello");
        return message;
    }

    @Test
    void loggedInUserCanViewOwnInbox() throws Exception {
        Message message = createMessage(buyer, seller);

        when(accountRepository.findById(1))
                .thenReturn(Optional.of(buyer));

        when(messageRepository
                .findBySenderOrReceiverOrderBySentAtDesc(buyer, buyer))
                .thenReturn(List.of(message));

        when(messageRepository.countByReceiverAndReadFalse(buyer))
                .thenReturn(1L);

        mockMvc.perform(get("/messages")
                        .session(sessionFor(buyer)))
                .andExpect(status().isOk())
                .andExpect(view().name("messages"))
                .andExpect(model().attribute("currentAccount", buyer))
                .andExpect(model().attribute("unreadCount", 1L))
                .andExpect(model().attribute("latestMessages",
        org.hamcrest.Matchers.hasSize(1)));

        verify(accountRepository).findById(1);
        verify(messageRepository)
                .findBySenderOrReceiverOrderBySentAtDesc(buyer, buyer);
        verify(messageRepository).countByReceiverAndReadFalse(buyer);
    }

    @Test
    void loggedOutUserCannotViewInbox() throws Exception {
        mockMvc.perform(get("/messages"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        verifyNoInteractions(accountRepository);
        verifyNoInteractions(messageRepository);
    }

    @Test
    void buyerCanOpenConversationWithSeller() throws Exception {
        Message message = createMessage(buyer, seller);

        when(accountRepository.findById(1))
                .thenReturn(Optional.of(buyer));

        when(accountRepository.findById(2))
                .thenReturn(Optional.of(seller));

        when(listingRepository.findById(10))
                .thenReturn(Optional.of(listing));

        when(messageRepository.findConversation(listing, buyer, seller))
                .thenReturn(List.of(message));

        mockMvc.perform(get("/messages/conversation/10/2")
                        .session(sessionFor(buyer)))
                .andExpect(status().isOk())
                .andExpect(view().name("conversation"))
                .andExpect(model().attribute("listing", listing))
                .andExpect(model().attribute("messages", List.of(message)))
                .andExpect(model().attribute("currentAccount", buyer))
                .andExpect(model().attribute("otherAccount", seller));

        verify(messageRepository)
                .markConversationAsRead(listing, seller, buyer);
    }

    @Test
    void sellerCanOpenConversationStartedByBuyer() throws Exception {
        Message message = createMessage(buyer, seller);

        when(accountRepository.findById(2))
                .thenReturn(Optional.of(seller));

        when(accountRepository.findById(1))
                .thenReturn(Optional.of(buyer));

        when(listingRepository.findById(10))
                .thenReturn(Optional.of(listing));

        when(messageRepository.findConversation(listing, seller, buyer))
                .thenReturn(List.of(message));

        mockMvc.perform(get("/messages/conversation/10/1")
                        .session(sessionFor(seller)))
                .andExpect(status().isOk())
                .andExpect(view().name("conversation"))
                .andExpect(model().attribute("currentAccount", seller))
                .andExpect(model().attribute("otherAccount", buyer));

        verify(messageRepository)
                .markConversationAsRead(listing, buyer, seller);
    }

    @Test
void buyerCanSeeSellerReplyInConversation() throws Exception {
    Message buyerMessage = createMessage(buyer, seller);

    Message sellerReply = createMessage(seller, buyer);
    sellerReply.setContent("Yes, the item is still available!");

    when(accountRepository.findById(1))
            .thenReturn(Optional.of(buyer));

    when(accountRepository.findById(2))
            .thenReturn(Optional.of(seller));

    when(listingRepository.findById(10))
            .thenReturn(Optional.of(listing));

    when(messageRepository.findConversation(listing, buyer, seller))
            .thenReturn(List.of(buyerMessage, sellerReply));

    mockMvc.perform(get("/messages/conversation/10/2")
                    .session(sessionFor(buyer)))
            .andExpect(status().isOk())
            .andExpect(view().name("conversation"))
            .andExpect(model().attribute(
                    "messages", List.of(buyerMessage, sellerReply)));
}

    @Test
    void unrelatedUserCannotOpenConversation() throws Exception {
        when(accountRepository.findById(3))
                .thenReturn(Optional.of(outsider));

        when(accountRepository.findById(1))
                .thenReturn(Optional.of(buyer));

        when(listingRepository.findById(10))
                .thenReturn(Optional.of(listing));

        mockMvc.perform(get("/messages/conversation/10/1")
                        .session(sessionFor(outsider)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/listings"));

        verify(messageRepository, never())
                .markConversationAsRead(any(), any(), any());
    }

    @Test
    void sellerCannotOpenConversationBeforeBuyerStartsIt() throws Exception {
        when(accountRepository.findById(2))
                .thenReturn(Optional.of(seller));

        when(accountRepository.findById(1))
                .thenReturn(Optional.of(buyer));

        when(listingRepository.findById(10))
                .thenReturn(Optional.of(listing));

        when(messageRepository.findConversation(listing, seller, buyer))
                .thenReturn(List.of());

        mockMvc.perform(get("/messages/conversation/10/1")
                        .session(sessionFor(seller)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/listings"));

        verify(messageRepository, never())
                .markConversationAsRead(any(), any(), any());
    }

    @Test
    void buyerCanSendMessageToSeller() throws Exception {
        when(accountRepository.findById(1))
                .thenReturn(Optional.of(buyer));

        when(accountRepository.findById(2))
                .thenReturn(Optional.of(seller));

        when(listingRepository.findById(10))
                .thenReturn(Optional.of(listing));

        when(messageRepository.findConversation(listing, buyer, seller))
                .thenReturn(List.of());

        mockMvc.perform(post("/messages/send")
                        .session(sessionFor(buyer))
                        .param("listingId", "10")
                        .param("otherAccountId", "2")
                        .param("content", "  Hello seller!  "))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/messages/conversation/10/2"));

        org.mockito.ArgumentCaptor<Message> captor =
                org.mockito.ArgumentCaptor.forClass(Message.class);

        verify(messageRepository).save(captor.capture());

        Message savedMessage = captor.getValue();

        org.junit.jupiter.api.Assertions.assertEquals(buyer, savedMessage.getSender());
        org.junit.jupiter.api.Assertions.assertEquals(seller, savedMessage.getReceiver());
        org.junit.jupiter.api.Assertions.assertEquals(listing, savedMessage.getListing());
        org.junit.jupiter.api.Assertions.assertEquals("Hello seller!", savedMessage.getContent());
    }

    @Test
void sellerCanReplyToBuyer() throws Exception {
    Message previousMessage = createMessage(buyer, seller);

    when(accountRepository.findById(2))
            .thenReturn(Optional.of(seller));

    when(accountRepository.findById(1))
            .thenReturn(Optional.of(buyer));

    when(listingRepository.findById(10))
            .thenReturn(Optional.of(listing));

    when(messageRepository.findConversation(listing, seller, buyer))
            .thenReturn(List.of(previousMessage));

    mockMvc.perform(post("/messages/send")
                    .session(sessionFor(seller))
                    .param("listingId", "10")
                    .param("otherAccountId", "1")
                    .param("content", "The item is still available!"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/messages/conversation/10/1"));

    org.mockito.ArgumentCaptor<Message> captor =
            org.mockito.ArgumentCaptor.forClass(Message.class);

    verify(messageRepository).save(captor.capture());

    Message savedMessage = captor.getValue();

    org.junit.jupiter.api.Assertions.assertEquals(
            seller, savedMessage.getSender());

    org.junit.jupiter.api.Assertions.assertEquals(
            buyer, savedMessage.getReceiver());

    org.junit.jupiter.api.Assertions.assertEquals(
            listing, savedMessage.getListing());

    org.junit.jupiter.api.Assertions.assertEquals(
            "The item is still available!", savedMessage.getContent());
}

    @Test
    void emptyMessageIsNotSaved() throws Exception {
        when(accountRepository.findById(1))
                .thenReturn(Optional.of(buyer));

        when(accountRepository.findById(2))
                .thenReturn(Optional.of(seller));

        when(listingRepository.findById(10))
                .thenReturn(Optional.of(listing));

        when(messageRepository.findConversation(listing, buyer, seller))
                .thenReturn(List.of());

        mockMvc.perform(post("/messages/send")
                        .session(sessionFor(buyer))
                        .param("listingId", "10")
                        .param("otherAccountId", "2")
                        .param("content", "   "))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/messages/conversation/10/2"));

        verify(messageRepository, never()).save(any(Message.class));
    }

    @Test
    void loggedOutUserCannotSendMessage() throws Exception {
        mockMvc.perform(post("/messages/send")
                        .param("listingId", "10")
                        .param("otherAccountId", "2")
                        .param("content", "Hello"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        verifyNoInteractions(accountRepository);
        verifyNoInteractions(listingRepository);
        verifyNoInteractions(messageRepository);
    }

    @Test
void userCannotStartConversationAboutSoldListing() throws Exception {
    listing.setStatus(ListingStatus.SOLD);

    when(listingRepository.findById(10))
            .thenReturn(Optional.of(listing));

    mockMvc.perform(get("/messages/start/10")
                    .session(sessionFor(buyer)))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/listings/10"));

    verify(messageRepository, never()).save(any(Message.class));
}

@Test
void sellerCannotMessageThemselves() throws Exception {
    when(accountRepository.findById(2))
            .thenReturn(Optional.of(seller));

    when(listingRepository.findById(10))
            .thenReturn(Optional.of(listing));

    mockMvc.perform(get("/messages/start/10")
                    .session(sessionFor(seller)))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/listings/10"));

    verify(messageRepository, never()).save(any(Message.class));
}
@Test
void inboxDisplaysSeparateConversationsForDifferentListings() throws Exception {
    Listing secondListing = new Listing();
    secondListing.setListingId(20);
    secondListing.setSeller(seller);
    secondListing.setStatus(ListingStatus.AVAILABLE);

    Message firstMessage = createMessage(buyer, seller);

    Message secondMessage = new Message();
    secondMessage.setSender(buyer);
    secondMessage.setReceiver(seller);
    secondMessage.setListing(secondListing);
    secondMessage.setContent("Interested in this item too!");

    when(accountRepository.findById(1))
            .thenReturn(Optional.of(buyer));

    when(messageRepository
            .findBySenderOrReceiverOrderBySentAtDesc(buyer, buyer))
            .thenReturn(List.of(firstMessage, secondMessage));

    when(messageRepository.countByReceiverAndReadFalse(buyer))
            .thenReturn(0L);

    mockMvc.perform(get("/messages")
                    .session(sessionFor(buyer)))
            .andExpect(status().isOk())
            .andExpect(view().name("messages"))
            .andExpect(model().attribute(
                    "latestMessages",
                    org.hamcrest.Matchers.hasSize(2)));
}

}
