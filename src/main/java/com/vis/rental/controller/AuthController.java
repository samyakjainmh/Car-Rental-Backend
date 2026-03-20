package com.vis.rental.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import com.vis.rental.Model.AuthenticationRequest;
import com.vis.rental.Model.AuthenticationResponse;
import com.vis.rental.dto.AuthResponse;
import com.vis.rental.dto.RegisterRequest;
import com.vis.rental.entity.Role;
import com.vis.rental.entity.User;
import com.vis.rental.repository.RoleRepository;
import com.vis.rental.repository.UserRespository;
import com.vis.rental.security.JwtUtil;
import com.vis.rental.security.MyUserDetailsService;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private UserRespository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private MyUserDetailsService userDetailsService;

    @Autowired
    private JwtUtil jwtUtil;

    // ================= LOGIN =================
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody AuthenticationRequest request) {

        System.out.println("LOGIN CONTROLLER HIT");

        try {
            authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                    request.getUsername(),
                    request.getPassword()
                )
            );

        } catch (BadCredentialsException e) {
            System.out.println("❌ INVALID CREDENTIALS");
            e.printStackTrace();
            return ResponseEntity
                    .status(401)
                    .body(new AuthResponse("Invalid username or password"));

        } catch (Exception e) {
            System.out.println("❌ AUTHENTICATION ERROR");
            e.printStackTrace();
            return ResponseEntity
                    .status(500)
                    .body(new AuthResponse("Authentication failed"));
        }

        System.out.println("✅ AUTHENTICATION SUCCESS");

        // Load user
        UserDetails userDetails =
                userDetailsService.loadUserByUsername(request.getUsername());

        try {
            String token = jwtUtil.generateToken(userDetails);

            System.out.println("✅ TOKEN GENERATED");
            System.out.println("JWT TOKEN = " + token);

            return ResponseEntity.ok(new AuthenticationResponse(token));

        } catch (Exception e) {
            System.out.println("❌ JWT GENERATION ERROR");
            e.printStackTrace();

            return ResponseEntity
                    .status(500)
                    .body(new AuthResponse("Token generation failed"));
        }
    }

    // ================= REGISTER =================
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@RequestBody RegisterRequest request) {

        System.out.println("REGISTER CONTROLLER HIT");

        // Check username
        if (userRepository.existsByUsername(request.getUsername())) {
            return ResponseEntity
                    .badRequest()
                    .body(new AuthResponse("Username already exists"));
        }

        // Create user
        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(
                new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder()
                        .encode(request.getPassword())
        );

        // Assign role
        Role userRole = roleRepository.findByRolename("USER")
                .orElseThrow(() -> new RuntimeException("ROLE USER not found"));

        user.getRoles().add(userRole);

        // Save user
        userRepository.save(user);

        System.out.println("✅ USER REGISTERED");

        // Auto login
        UserDetails userDetails =
                userDetailsService.loadUserByUsername(user.getUsername());

        String token = jwtUtil.generateToken(userDetails);

        System.out.println("✅ AUTO LOGIN TOKEN GENERATED");

        return ResponseEntity.ok(new AuthResponse(token));
    }
}