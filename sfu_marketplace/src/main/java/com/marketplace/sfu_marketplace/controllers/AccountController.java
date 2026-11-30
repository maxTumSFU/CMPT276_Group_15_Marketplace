
package com.marketplace.sfu_marketplace.controllers;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.marketplace.sfu_marketplace.models.Account;
import java.util.List;
import java.util.Map;

import com.marketplace.sfu_marketplace.repositories.AccountRepository;
import com.marketplace.sfu_marketplace.repositories.ListingRepository;
import com.marketplace.sfu_marketplace.models.Listing;

import com.marketplace.sfu_marketplace.models.AccountRole;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@Controller
public class AccountController {

    private AccountRepository accountRepository;
    private ListingRepository listingRepository;

    private BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    public AccountController(
            AccountRepository accountRepository,
            ListingRepository listingRepository) {

        this.accountRepository = accountRepository;
        this.listingRepository = listingRepository;
    }
    @GetMapping("/")
    public String redirectToRegister() {
    return "redirect:/register";
}

    // Register page
    @GetMapping("/register")
    public String getRegister(HttpSession session) {

        Account account = (Account) session.getAttribute("session_account");

        if (account != null) {
            return "redirect:/account";
        }

        return "register";
    }

    @PostMapping("/register")
    public String register(
            @RequestParam String username,
            @RequestParam String email,
            @RequestParam String password,
            Model model) {

        //only allow SFU email addresses to register
        if (email == null || !email.trim().toLowerCase().endsWith("@sfu.ca")) {
            return "register";
        }

        //forbid already used e-mails to register
        List<Account> existingAccounts = accountRepository.findByEmail(email);

           email = email.strip();

        if (accountRepository.existsByEmailIgnoreCase(email)) {
        return "register";
        }

        Account account = new Account();
        
        account.setUsername(username);
        account.setEmail(email.trim());
        account.setPassword(passwordEncoder.encode(password));
        account.setRole(AccountRole.USER);

        accountRepository.save(account);

        return "redirect:/login";
    }

    //login page
    @GetMapping("/login")
    public String getLogin(
            Model model,
            HttpServletRequest request,
            HttpSession session,
            HttpServletResponse response) {

        Account account =
                (Account) session.getAttribute("session_account");

        if (account == null) {
            return "login";
        } else {

            response.setHeader(
                    "Cache-Control",
                    "no-cache, no-store, must-revalidate");
            response.setHeader("Pragma", "no-cache");
            response.setHeader("Expires", "0");

            model.addAttribute("account", account);

            return "account";
        }
    }

    @PostMapping("/login")
    public String login(
            @RequestParam Map<String, String> formData,
            Model model,
            HttpServletRequest request,
            HttpSession session,
            HttpServletResponse response) {

        String email = formData.get("email");
        String password = formData.get("password");

        List<Account> accounts =
                accountRepository.findByEmail(email);

        if (accounts.isEmpty()) {
            model.addAttribute("error", "Email not found.");
            return "login";
        }

        Account account = accounts.get(0);

        if (!passwordEncoder.matches(
                password, account.getPassword())) {

            model.addAttribute("error", "Incorrect password.");
            return "login";

        } else {
            if (account.isBanned()) {
            model.addAttribute("error", "This account has been banned.");
            return "login";
            }
            request.getSession().setAttribute(
                    "session_account", account);

            response.setHeader(
                    "Cache-Control",
                    "no-cache, no-store, must-revalidate");
            response.setHeader("Pragma", "no-cache");
            response.setHeader("Expires", "0");

            model.addAttribute("account", account);

            return "redirect:/listings";
        }
    }

    // Account page
    @GetMapping("/account")
    public String showAccount(
            HttpSession session,
            Model model,
            HttpServletResponse response) {

        Account account =
                (Account) session.getAttribute("session_account");

        if (account == null) {
            return "redirect:/login";
        }

        response.setHeader(
                "Cache-Control",
                "no-cache, no-store, must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setHeader("Expires", "0");

        model.addAttribute("account", account);

        return "account";
    }

    // Display the listings posted by the logged-in user
    @GetMapping("/my-listings")
    @Transactional(readOnly = true)
    public String showMyListings(
            HttpSession session,
            Model model) {

        Account sessionAccount =
                (Account) session.getAttribute("session_account");

        if (sessionAccount == null) {
            return "redirect:/login";
        }

        Account account = accountRepository
                .findById(sessionAccount.getAccountId())
                .orElse(null);

        if (account == null) {
            return "redirect:/login";
        }

        List<Integer> listingIds = account.getListingIds();

        List<Listing> listings;

        if (listingIds == null || listingIds.isEmpty()) {
            listings = List.of();
        } else {
            listings =
                    listingRepository.findByListingIdIn(listingIds);
        }

        model.addAttribute("account", account);
        model.addAttribute("listings", listings);

        return "my-listings";
    }

    // Logout
    @PostMapping("/logout")
    public String logout(HttpSession session) {

        session.invalidate();

        return "redirect:/login";
    }
}
