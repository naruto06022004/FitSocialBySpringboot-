package com.example.authservice.service;


import com.example.authservice.request.LoginRequestDto;
import com.example.authservice.request.UserRegistrationDto;
import com.example.authservice.response.AuthSessionResponseDto;

public interface UserService {
    void createUser(UserRegistrationDto userRegistrationDto);

    AuthSessionResponseDto login(LoginRequestDto loginRequestDto);

    AuthSessionResponseDto registerAndLogin(UserRegistrationDto dto);
}