package com.ecol.authService.mapper;

import com.ecol.authService.dto.authRequestDto.AuthRequestDto;
import com.ecol.authService.dto.userResponseDto.UserResponseDto;
import com.ecol.authService.entity.User;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(
        componentModel = "spring",
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE
)
public interface UserMapper {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "firstName", source = "firstName")
    @Mapping(target = "lastName",  source = "lastName")
    @Mapping(target = "email",     source = "email")
    User toEntity(AuthRequestDto dto);

    UserResponseDto toResponseDto(User user);
}