package com.example.demo.controller;

import jakarta.validation.Valid;
import com.example.demo.dto.RegisterRequestDTO;
import com.example.demo.dto.LoginRequestDTO;
import com.example.demo.dto.AuthResponseDTO;
import com.example.demo.dto.RefreshTokenRequestDTO;
import com.example.demo.service.UserService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private UserService userService;

    @PostMapping("/register")
    public String registerUser(
            @Valid @RequestBody RegisterRequestDTO request
    ) {
        userService.registerUser(request);
        return "User Registered Successfully";
    }

    @GetMapping("/test")
    public String test() {
        return "HELLO";
    }

    @PostMapping("/login")
    public AuthResponseDTO loginUser(
            @Valid @RequestBody LoginRequestDTO request
    ) {
        return userService.loginUser(request);
    }

    @PostMapping("/refresh-token")
    public AuthResponseDTO refreshToken(
            @Valid @RequestBody RefreshTokenRequestDTO request
    ) {
        return userService.refreshAccessToken(request.getRefreshToken());
    }

    @GetMapping("/student")
    public String studentApi() {
        return "Welcome Student 😄";
    }

    @GetMapping("/teacher")
    public String teacherApi() {
        return "Welcome Teacher 😎";
    }

    @GetMapping("/admin")
    public String adminApi() {
        return "Welcome Admin 😈";
    }

    @PutMapping("/admin/approve-teacher/{id}")
    public String approveTeacher(
            @PathVariable Long id
    ) {
        userService.approveTeacher(id);
        return "Teacher Approved Successfully 😎";
    }



    @GetMapping("/admin/list-users")
    public List<Map<String, Object>> listUsers() {
        return userService.getAllUsersBasicInfo();
}
}