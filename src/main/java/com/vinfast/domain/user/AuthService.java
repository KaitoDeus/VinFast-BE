package com.vinfast.domain.user;

import com.vinfast.common.config.JwtTokenProvider;
import com.vinfast.common.enums.UserRole;
import com.vinfast.common.service.EmailService;
import com.vinfast.domain.user.dto.AuthDTO;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final OtpVerificationRepository otpRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtTokenProvider tokenProvider;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    private static final SecureRandom RANDOM = new SecureRandom();

    public AuthService(AuthenticationManager authenticationManager,
                       UserRepository userRepository,
                       RoleRepository roleRepository,
                       OtpVerificationRepository otpRepository,
                       RefreshTokenRepository refreshTokenRepository,
                       JwtTokenProvider tokenProvider,
                       PasswordEncoder passwordEncoder,
                       EmailService emailService) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.otpRepository = otpRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.tokenProvider = tokenProvider;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
    }

    public AuthDTO.LoginResponse authenticate(AuthDTO.LoginRequest request) {
        String identifier = request.getIdentifier();
        if (identifier.isBlank()) {
            throw new IllegalArgumentException("Username or Email is required");
        }

        // Locate user by username or email
        User user = userRepository.findByUsername(identifier)
                .or(() -> userRepository.findByEmail(identifier))
                .orElseThrow(() -> new BadCredentialsException("Invalid username or password"));

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(user.getUsername(), request.getPassword()));

        SecurityContextHolder.getContext().setAuthentication(authentication);

        user.setLastLogin(LocalDateTime.now());
        userRepository.saveAndFlush(user);

        String accessToken = tokenProvider.generateToken(authentication);
        String refreshToken = createOrUpdateRefreshToken(user);

        List<String> roleNames = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toList());

        String primaryRole = roleNames.isEmpty() ? "CLIENT" : roleNames.get(0).replace("ROLE_", "");

        AuthDTO.UserSummary userSummary = AuthDTO.UserSummary.builder()
                .id(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .role(primaryRole)
                .avatar(user.getAvatarUrl())
                .roles(roleNames)
                .build();

        return AuthDTO.LoginResponse.builder()
                .accessToken(accessToken)
                .token(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(900L)
                .user(userSummary)
                .build();
    }

    public AuthDTO.RegisterResponse registerUser(AuthDTO.RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email is already registered: " + request.getEmail());
        }

        String username = request.getEmail().split("@")[0];
        if (userRepository.existsByUsername(username)) {
            username = username + "_" + System.currentTimeMillis() % 10000;
        }

        Role clientRole = roleRepository.findByName(UserRole.CLIENT.name())
                .or(() -> roleRepository.findByName("ROLE_CLIENT"))
                .orElseGet(() -> roleRepository.save(Role.builder().name(UserRole.CLIENT.name()).description("Client role").build()));

        User newUser = User.builder()
                .username(username)
                .email(request.getEmail())
                .fullName(request.getFullName())
                .password(passwordEncoder.encode(request.getPassword()))
                .active(true)
                .roles(new HashSet<>(Set.of(clientRole)))
                .build();

        User savedUser = userRepository.save(newUser);

        return AuthDTO.RegisterResponse.builder()
                .userId(savedUser.getId())
                .email(savedUser.getEmail())
                .fullName(savedUser.getFullName())
                .role("CLIENT")
                .build();
    }

    public AuthDTO.OtpResponse sendPasswordResetOtp(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email is required");
        }

        // Verify email existence
        if (!userRepository.existsByEmail(email.trim())) {
            throw new IllegalArgumentException("No account found registered with email: " + email);
        }

        // Check 30-second rate limiting
        Optional<OtpVerification> lastOtp = otpRepository.findTopByEmailOrderByCreatedAtDesc(email.trim());
        if (lastOtp.isPresent()) {
            LocalDateTime lastCreatedAt = lastOtp.get().getCreatedAt();
            if (lastCreatedAt != null && lastCreatedAt.plusSeconds(30).isAfter(LocalDateTime.now())) {
                long remainingSeconds = ChronoUnit.SECONDS.between(LocalDateTime.now(), lastCreatedAt.plusSeconds(30));
                throw new IllegalArgumentException("Please wait " + Math.max(1, remainingSeconds) + " seconds before requesting a new OTP");
            }
        }

        // Generate 6-digit OTP
        int code = 100000 + RANDOM.nextInt(900000);
        String otpCode = String.valueOf(code);

        OtpVerification verification = OtpVerification.builder()
                .email(email.trim())
                .otpCode(otpCode)
                .purpose("RESET_PASSWORD")
                .expiresAt(LocalDateTime.now().plusMinutes(5))
                .isUsed(false)
                .attemptsCount(0)
                .createdAt(LocalDateTime.now())
                .build();

        otpRepository.save(verification);
        emailService.sendPasswordResetOtpEmail(email.trim(), otpCode, 5);

        return AuthDTO.OtpResponse.builder()
                .email(email.trim())
                .resendAvailableInSeconds(30)
                .expiresInSeconds(300)
                .build();
    }

    public void resetPasswordWithOtp(AuthDTO.ResetPasswordRequest request) {
        OtpVerification verification = otpRepository
                .findTopByEmailAndPurposeAndIsUsedFalseOrderByCreatedAtDesc(request.getEmail().trim(), "RESET_PASSWORD")
                .orElseThrow(() -> new IllegalArgumentException("No active OTP request found for email: " + request.getEmail()));

        if (verification.isExpired()) {
            throw new IllegalArgumentException("OTP code has expired. Please request a new code.");
        }

        if (verification.getAttemptsCount() >= 5) {
            throw new IllegalArgumentException("Maximum verification attempts exceeded. Please request a new OTP.");
        }

        if (!verification.getOtpCode().equals(request.getOtpCode().trim())) {
            verification.setAttemptsCount(verification.getAttemptsCount() + 1);
            otpRepository.save(verification);
            throw new IllegalArgumentException("Invalid OTP code. Please try again.");
        }

        User user = userRepository.findByEmail(request.getEmail().trim())
                .orElseThrow(() -> new IllegalArgumentException("User account not found"));

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        verification.setIsUsed(true);
        otpRepository.save(verification);
    }

    public AuthDTO.UserSummary getCurrentUserProfile(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new org.springframework.security.authentication.InsufficientAuthenticationException("User not authenticated");
        }

        User user = userRepository.findByUsername(authentication.getName())
                .or(() -> userRepository.findByEmail(authentication.getName()))
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + authentication.getName()));

        List<String> roleNames = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toList());

        String primaryRole = roleNames.isEmpty() ? "CLIENT" : roleNames.get(0).replace("ROLE_", "");

        return AuthDTO.UserSummary.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .phone(user.getPhone())
                .serviceCenter(user.getServiceCenter())
                .role(primaryRole)
                .avatar(user.getAvatarUrl())
                .roles(roleNames)
                .build();
    }

    public AuthDTO.UserSummary updateCurrentUserProfile(Authentication authentication, AuthDTO.UpdateProfileRequest request) {
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new org.springframework.security.authentication.InsufficientAuthenticationException("User not authenticated");
        }
        User user = userRepository.findByUsername(authentication.getName())
                .or(() -> userRepository.findByEmail(authentication.getName()))
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + authentication.getName()));

        user.setFullName(request.getFullName().trim());
        if (request.getPhone() != null) {
            user.setPhone(request.getPhone().trim());
        }
        if (request.getAvatarUrl() != null) {
            String trimmed = request.getAvatarUrl().trim();
            if (!trimmed.isEmpty() && !trimmed.startsWith("http://") && !trimmed.startsWith("https://") && !trimmed.startsWith("/")) {
                throw new IllegalArgumentException("Avatar URL must start with http://, https://, or /");
            }
            user.setAvatarUrl(trimmed.isEmpty() ? null : trimmed);
        }
        userRepository.save(user);
        return getCurrentUserProfile(authentication);
    }

    public void changePassword(Authentication authentication, AuthDTO.ChangePasswordRequest request) {
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new org.springframework.security.authentication.InsufficientAuthenticationException("User not authenticated");
        }
        User user = userRepository.findByUsername(authentication.getName())
                .or(() -> userRepository.findByEmail(authentication.getName()))
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + authentication.getName()));

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new BadCredentialsException("Current password is incorrect");
        }
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }

    public AuthDTO.LoginResponse refreshAccessToken(String rawRefreshToken) {
        RefreshToken refreshToken = refreshTokenRepository.findByToken(rawRefreshToken)
                .orElseThrow(() -> new BadCredentialsException("Invalid refresh token"));

        if (refreshToken.getExpiryDate() == null || refreshToken.getExpiryDate().isBefore(Instant.now())) {
            refreshTokenRepository.delete(refreshToken);
            throw new BadCredentialsException("Refresh token has expired. Please sign in again.");
        }

        User user = refreshToken.getUser();
        List<org.springframework.security.core.authority.SimpleGrantedAuthority> authorities = user.getRoles().stream()
                .map(r -> {
                    String name = r.getName();
                    return new org.springframework.security.core.authority.SimpleGrantedAuthority(
                            name.startsWith("ROLE_") ? name : "ROLE_" + name);
                })
                .collect(Collectors.toList());

        Authentication auth = new UsernamePasswordAuthenticationToken(user.getUsername(), null, authorities);
        String newAccessToken = tokenProvider.generateToken(auth);
        List<String> roleNames = authorities.stream().map(GrantedAuthority::getAuthority).collect(Collectors.toList());
        String primaryRole = roleNames.isEmpty() ? "CLIENT" : roleNames.get(0).replace("ROLE_", "");

        return AuthDTO.LoginResponse.builder()
                .accessToken(newAccessToken)
                .token(newAccessToken)
                .refreshToken(refreshToken.getToken())
                .tokenType("Bearer")
                .expiresIn(900L)
                .user(AuthDTO.UserSummary.builder()
                        .id(user.getId())
                        .email(user.getEmail())
                        .fullName(user.getFullName())
                        .role(primaryRole)
                        .avatar(user.getAvatarUrl())
                        .roles(roleNames)
                        .build())
                .build();
    }

    private String createOrUpdateRefreshToken(User user) {
        String tokenString = UUID.randomUUID().toString();
        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .token(tokenString)
                .expiryDate(Instant.now().plus(7, ChronoUnit.DAYS))
                .build();

        refreshTokenRepository.save(refreshToken);
        return tokenString;
    }
}
