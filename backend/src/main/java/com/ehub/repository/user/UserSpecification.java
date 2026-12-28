package com.ehub.repository.user;

import com.ehub.entity.user.User;
import com.ehub.entity.user.UserRole;
import com.ehub.entity.user.UserStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class UserSpecification {
    private UserSpecification() {}

    public static Specification<User> adminSearch(String keyword, UserRole role, UserStatus status) {
        return (root, query, builder) -> {
            List<Predicate> filters = new ArrayList<>();
            if (keyword != null && !keyword.isBlank()) {
                String term = keyword.strip().toLowerCase(Locale.ROOT)
                        .replace("!", "!!").replace("%", "!%").replace("_", "!_");
                String pattern = "%" + term + "%";
                filters.add(builder.or(
                        builder.like(builder.lower(root.get("email")), pattern, '!'),
                        builder.like(builder.lower(root.get("displayName")), pattern, '!'),
                        builder.like(builder.lower(root.get("fullName")), pattern, '!')));
            }
            if (role != null) {
                filters.add(builder.equal(root.get("role"), role));
            }
            if (status != null) {
                filters.add(builder.equal(root.get("status"), status));
            }
            return builder.and(filters.toArray(Predicate[]::new));
        };
    }
}
