package github.salex9206.user.auth.api.dto.admin;

import java.util.List;

public record AdminUserPageResponse(
        List<AdminUserSummary> items,
        int page, int size, long totalElements, int totalPages
) {}
