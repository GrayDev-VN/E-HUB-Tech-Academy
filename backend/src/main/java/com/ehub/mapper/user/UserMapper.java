package com.ehub.mapper.user;

import com.ehub.dto.user.UserResponse;
import com.ehub.entity.user.User;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface UserMapper {
    UserResponse toResponse(User user);
}
