package github.salex9206.user.auth.service;

import github.salex9206.user.auth.api.dto.admin.AdminUserPageResponse;
import github.salex9206.user.auth.api.dto.admin.AdminUserSummary;
import github.salex9206.user.auth.api.dto.admin.UpdateRoleRequest;
import github.salex9206.user.auth.domain.User;
import github.salex9206.user.auth.domain.UserRole;
import github.salex9206.user.auth.domain.UserRoleId;
import github.salex9206.user.auth.exception.InvalidUserStateException;
import github.salex9206.user.auth.exception.SelfActionForbiddenException;
import github.salex9206.user.auth.exception.UserNotFoundException;
import github.salex9206.user.auth.repository.RoleRepository;
import github.salex9206.user.auth.repository.UserRepository;
import github.salex9206.user.auth.security.Role;
import github.salex9206.user.auth.security.UserStatus;
import github.salex9206.user.profile.api.ProfileFacade;
import github.salex9206.user.shared.UserProfileShared;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminUserService {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final ProfileFacade facade;


    /* ---------- READ (ADM-1) ---------- */

    @Transactional(readOnly = true)
    public AdminUserPageResponse list(int page, int size, String filter) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 100));
        Page<User> userPage = (filter != null && !filter.isBlank())
                ? userRepository.search("%" + filter.toLowerCase().trim() + "%", pageable)
                : userRepository.findAll(pageable);

        List<UUID> ids = userPage.getContent().stream().map(User::getId).toList();

        // batch-fetch ролей — один запрос вместо N+1
        Map<UUID, Set<Role>> rolesByUser = ids.isEmpty()
                ? Map.of()
                : roleRepository.findByUserIds(ids).stream()
                .collect(Collectors.groupingBy(
                        ur -> ur.getId().getUserId(),
                        Collectors.mapping(ur -> ur.getId().getRole(), Collectors.toSet())));

        List<AdminUserSummary> items = userPage.getContent().stream()
                .map(u -> new AdminUserSummary(
                        u.getId(),
                        facade.getProfile(u.getId()).map(UserProfileShared::getDisplayName).orElse(""),
                        u.getUsername(),
                        u.getEmail(),
                        u.getStatus().name(),
                        pickPrimaryRole(rolesByUser.getOrDefault(u.getId(), Set.of())).name()))
                .toList();

        return new AdminUserPageResponse(items, userPage.getNumber(), userPage.getSize(),
                userPage.getTotalElements(), userPage.getTotalPages());
    }

    /* ---------- BLOCK / UNBLOCK (ADM-1) ---------- */

    @Transactional
    public void blockUser(UUID actorId, UUID targetId) {
        if (actorId.equals(targetId)) {
            throw new SelfActionForbiddenException("Нельзя заблокировать самого себя");
        }
        User user = userRepository.findById(targetId)
                .orElseThrow(() -> new UserNotFoundException(targetId.toString()));

        if (user.getStatus() == UserStatus.BLOCKED) return;           // идемпотентно
        if (user.getStatus() == UserStatus.DELETED) {
            throw new InvalidUserStateException("Нельзя заблокировать удалённого пользователя");
        }

        user.setStatus(UserStatus.BLOCKED);
        userRepository.save(user);
    }

    @Transactional
    public void unblockUser(UUID actorId, UUID targetId) {
        User user = userRepository.findById(targetId)
                .orElseThrow(() -> new UserNotFoundException(targetId.toString()));

        if (user.getStatus() == UserStatus.ACTIVE) return;           // идемпотентно
        if (user.getStatus() == UserStatus.DELETED) {
            throw new InvalidUserStateException("Нельзя разблокировать удалённого пользователя");
        }

        user.setStatus(UserStatus.ACTIVE);
        userRepository.save(user);
    }

    /* ---------- UPDATE ROLE (ADM-2) ---------- */

    @Transactional
    public void updateRole(UUID actorId, UUID targetId, UpdateRoleRequest req) {
        Role newRole = Role.valueOf(req.role());
        User user = userRepository.findById(targetId)
                .orElseThrow(() -> new UserNotFoundException(targetId.toString()));

        Set<Role> currentRoles = roleRepository.findByUserIds(List.of(targetId)).stream()
                .map(ur -> ur.getId().getRole()).collect(Collectors.toSet());
        Role currentPrimary = pickPrimaryRole(currentRoles);

        if (newRole == currentPrimary) return;

        if (actorId.equals(targetId) && currentPrimary == Role.ADMIN) {
            throw new SelfActionForbiddenException("Нельзя снять роль ADMIN с самого себя");
        }

        roleRepository.deleteByIdUserId(targetId);
        roleRepository.save(UserRole.builder()
                .id(new UserRoleId(targetId, newRole))
                .build());
    }

    /* ---------- helpers ---------- */

    private Role pickPrimaryRole(Set<Role> roles) {
        if (roles.contains(Role.ADMIN)) return Role.ADMIN;
        if (roles.contains(Role.MODERATOR)) return Role.MODERATOR;
        return Role.USER;
    }
}