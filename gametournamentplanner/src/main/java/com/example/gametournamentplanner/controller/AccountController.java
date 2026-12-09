
package com.example.gametournamentplanner.controller;

import com.example.gametournamentplanner.dto.*;
import com.example.gametournamentplanner.model.Account;
import com.example.gametournamentplanner.service.AccountService;
import com.example.gametournamentplanner.service.JwtService;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletResponse;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountService service;
    private final JwtService jwtService;

    public AccountController(
            AccountService service,
            JwtService jwtService) {
        this.service = service;
        this.jwtService = jwtService;
    }

    // Get all accounts
    @GetMapping
    public List<AccountResponse> getAllAccounts() {
        return service.getAccounts()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Register account
    @PostMapping
    public AccountResponse createAccount(
            @RequestBody CreateAccountRequest request) {

        Account account = new Account();
        account.setName(request.name());
        account.setEmailAddress(request.emailAddress());
        account.setPassword(request.password());

        Account saved = service.createAccount(account);

        return toResponse(saved);
    }

    // Login
    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(
            @RequestBody LoginRequest request,
            HttpServletResponse response) {

        Account account = service.login(
                request.emailAddress(),
                request.password());

        String token = jwtService.generateToken(account.getId());

        ResponseCookie cookie = ResponseCookie
                .from("access_token", token)
                .httpOnly(true)
                .secure(false)
                .sameSite("Lax")
                .path("/")
                .maxAge(Duration.ofHours(24))
                .build();

        response.addHeader(
                HttpHeaders.SET_COOKIE,
                cookie.toString());

        return ResponseEntity.ok(Map.of(
                "id", account.getId(),
                "name", account.getName(),
                "emailAddress", account.getEmailAddress()
        ));
    }

    // Get currently authenticated account
    @GetMapping("/me")
    public AccountResponse getMyAccount(
            Authentication authentication) {

        Long accountId = getAuthenticatedAccountId(authentication);

        Account account = service.getSpecificAccount(accountId)
                .orElseThrow(() ->
                        new RuntimeException("Account not found."));

        return toResponse(account);
    }

    // Update password
    @PutMapping("/me/password")
    public AccountResponse updatePassword(
            Authentication authentication,
            @RequestBody UpdatePasswordRequest request) {

        Long accountId = getAuthenticatedAccountId(authentication);

        return toResponse(
                service.updatePassword(accountId, request)
        );
    }

    // Update email
    @PutMapping("/me/email")
    public AccountResponse updateEmail(
            Authentication authentication,
            @RequestBody UpdateEmailRequest request) {

        Long accountId = getAuthenticatedAccountId(authentication);

        return toResponse(
                service.updateEmail(accountId, request)
        );
    }

    // Update profile
    @PutMapping("/me/profile")
    public AccountResponse updateProfile(
            Authentication authentication,
            @RequestBody UpdateProfileRequest request) {

        Long accountId = getAuthenticatedAccountId(authentication);

        return toResponse(
                service.updateProfile(accountId, request)
        );
    }

    // Extract account ID from JWT authentication
    private Long getAuthenticatedAccountId(
            Authentication authentication) {

        return Long.valueOf(authentication.getName());
    }

    // Convert Account entity into safe response DTO
    private AccountResponse toResponse(Account account) {

        return new AccountResponse(
                account.getId(),
                account.getName(),
                account.getEmailAddress()
        );
    }
}
