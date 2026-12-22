package com.demo.wellness_center.adapter.web.service;

import com.demo.wellness_center.adapter.web.dto.AuthDto;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

public interface UserService {
    public AuthDto.UserResponse register(AuthDto.RegisterRequest r);
    public AuthDto.UserResponse getProfile(UUID id);
    public AuthDto.UserResponse updateProfile(UUID id, AuthDto.UpdateProfileRequest r);
    public List<AuthDto.UserResponse> listUsers(int page, int size);
    public AuthDto.UserResponse updatePermissions(UUID id, AuthDto.PermissionsRequest r);
    public AuthDto.UserResponse updatePhoto(UUID id, MultipartFile file);
    public AuthDto.UserResponse deletePhoto(UUID id);
}