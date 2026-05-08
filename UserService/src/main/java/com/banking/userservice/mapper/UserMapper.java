package com.banking.userservice.mapper;

import com.banking.userservice.dto.request.UpdateProfileRequest;
import com.banking.userservice.dto.response.UserResponse;
import com.banking.userservice.entity.User;
import org.mapstruct.*;

import java.util.List;

@Mapper(
        componentModel = "spring",
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE
)
public interface UserMapper {

    @Mapping(source = "usernameValue", target = "username")
    UserResponse toUserResponse(User user);

    @IterableMapping(elementTargetType = UserResponse.class)
    List<UserResponse> toUserResponseList(List<User> users);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "email", ignore = true)
    @Mapping(target = "username", ignore = true)
    @Mapping(target = "password", ignore = true)
    @Mapping(target = "role", ignore = true)
    @Mapping(target = "enabled", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "authorities", ignore = true)
    void updateUserFromRequest(UpdateProfileRequest request, @MappingTarget User user);
}
