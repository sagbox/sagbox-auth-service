package com.sagbox.auth.mapper;

import com.sagbox.auth.dto.response.UserResponse;
import com.sagbox.auth.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * MapStruct mapper: converts User entity ↔ UserResponse DTO.
 *
 * @Mapper(componentModel = "spring") makes this a Spring bean —
 * you can @Autowired inject it like any other service.
 *
 * At compile time, MapStruct reads this interface and generates
 * a UserMapperImpl.java class with the actual mapping code.
 * No reflection at runtime = zero performance overhead.
 *
 * @Mapping: tells MapStruct how to map fields with different names.
 * "isVerified" (entity) → "verified" (DTO).
 * Fields with matching names (id, email, name) are mapped automatically.
 */
@Mapper(componentModel = "spring")
public interface UserMapper {

    @Mapping(source = "verified", target = "verified")
    UserResponse toResponse(User user);
}
