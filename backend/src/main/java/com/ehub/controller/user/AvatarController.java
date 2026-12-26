package com.ehub.controller.user;

import com.ehub.common.ApiResponse;
import com.ehub.dto.user.UserResponse;
import com.ehub.service.user.AvatarService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class AvatarController {
    private final AvatarService avatars;

    @PostMapping(value = "/me/avatar", consumes = "multipart/form-data")
    public ApiResponse<UserResponse> upload(JwtAuthenticationToken auth, @RequestPart MultipartFile file) {
        return ApiResponse.success(avatars.replace(UUID.fromString(auth.getName()), file));
    }

    @GetMapping("/avatars/{owner}/{version}")
    public ResponseEntity<Void> image(@PathVariable UUID owner, @PathVariable UUID version) {
        String url = avatars.imageUrl(owner, version);
        return url == null ? ResponseEntity.notFound().build()
                : ResponseEntity.status(302).location(URI.create(url)).build();
    }
}
