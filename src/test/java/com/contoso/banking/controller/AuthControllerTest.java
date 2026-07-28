package com.contoso.banking.controller;

import com.contoso.banking.dto.AuthDtos.AuthResponse;
import com.contoso.banking.dto.AuthDtos.LoginRequest;
import com.contoso.banking.service.AuthService;
import com.contoso.banking.security.JwtService;
import com.contoso.banking.security.CustomUserDetailsService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper objectMapper;
    @MockBean AuthService authService;
    @MockBean JwtService jwtService;
    @MockBean CustomUserDetailsService customUserDetailsService;

    @Test
    void loginAcceptsValidPayload() throws Exception {
        when(authService.login(any())).thenReturn(
            new AuthResponse("token", "Bearer", 3600, "Demo", "demo@example.com"));

        mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new LoginRequest("demo@example.com", "Strong@1234"))))
            .andExpect(status().isOk());
    }

    @Test
    void loginRejectsInvalidEmail() throws Exception {
        mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"invalid\",\"password\":\"x\"}"))
            .andExpect(status().isBadRequest());
    }
}
