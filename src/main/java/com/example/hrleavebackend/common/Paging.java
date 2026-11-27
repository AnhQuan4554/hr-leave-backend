package com.example.hrleavebackend.common;

import org.springframework.data.domain.Pageable;
import java.util.Set;

public final class Paging {
    private Paging() {}
    public static void validate(Pageable page, String... fields) {
        Set<String> allowed = Set.of(fields);
        if (page.getSort().stream().anyMatch(order -> !allowed.contains(order.getProperty()))) {
            throw AppException.badRequest("INVALID_SORT", "Trường sắp xếp không hợp lệ");
        }
    }
    public static String like(String text) {
        return "%" + text.trim().toLowerCase(java.util.Locale.ROOT).replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }
}
