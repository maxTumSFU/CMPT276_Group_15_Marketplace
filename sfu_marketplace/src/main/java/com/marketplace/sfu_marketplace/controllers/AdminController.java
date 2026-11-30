package com.marketplace.sfu_marketplace.controllers;

import com.marketplace.sfu_marketplace.models.Account;
import com.marketplace.sfu_marketplace.models.AccountRole;
import com.marketplace.sfu_marketplace.models.Listing;
import com.marketplace.sfu_marketplace.repositories.AccountRepository;
import com.marketplace.sfu_marketplace.repositories.ListingRepository;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AdminController {

    private final AccountRepository accountRepository;
    private final ListingRepository listingRepository;

    public AdminController(AccountRepository accountRepository,  ListingRepository listingRepository){
        this.accountRepository = accountRepository;
        this.listingRepository = listingRepository;
    }

    @GetMapping("/admin")
    public String getAllUsers(
        Model model,
        HttpSession session){

             if (!requireAdmin(session)) {
            return "redirect:/login";
        }

        model.addAttribute("accounts", accountRepository.findAll());
        return "admin";
    }

 @GetMapping("/admin/accounts/{id}")
    @Transactional(readOnly = true)
    public String getAccountListings(@PathVariable("id") Integer id,
                                     Model model, HttpSession session) {
        if (!requireAdmin(session)) {
            return "redirect:/login";
        }

        Account selectedAccount = accountRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Account not found"));

        List<Integer> listingIds = selectedAccount.getListingIds();
        List<Listing> listings = listingIds == null || listingIds.isEmpty()
                ? List.of()
                : listingRepository.findByListingIdIn(listingIds);

        model.addAttribute("selectedAccount", selectedAccount);
        model.addAttribute("listings", listings);
        String banToken = (String) session.getAttribute("adminBanToken");
        if (banToken == null) {
            banToken = UUID.randomUUID().toString();
            session.setAttribute("adminBanToken", banToken);
            }
model.addAttribute("banToken", banToken);
        return "admin-account";
    }

    private boolean requireAdmin(HttpSession session) {
        Account sessionAccount = (Account) session.getAttribute("session_account");
        if (sessionAccount == null) {
            return false;
        }

        List<Account> matches = accountRepository.findByEmail(sessionAccount.getEmail());
        if (matches.size() != 1) {
            session.invalidate();
            return false;
        }

        if (matches.get(0).getRole() != AccountRole.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        return true;
    }
    @PostMapping("/admin/accounts/{id}/ban")
    public String banAccount(@PathVariable("id") Integer id,
                         @RequestParam("banToken") String banToken,
                         HttpSession session) {
    if (!requireAdmin(session)) {
        return "redirect:/login";
    }

    if (!banToken.equals(session.getAttribute("adminBanToken"))) {
        throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }

    Account selectedAccount = accountRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Account not found"));

    if (selectedAccount.getRole() == AccountRole.ADMIN) {
        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN, "Admin accounts cannot be banned");
    }

    selectedAccount.setBanned(true);
    accountRepository.save(selectedAccount);
    return "redirect:/admin/accounts/" + id;
}
}
