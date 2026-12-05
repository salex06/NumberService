package github.salex9206.number.api;

import github.salex9206.number.api.dto.*;
import github.salex9206.number.service.NumberService;
import github.salex9206.shared.auth.principal.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@Slf4j
public class NumberController {
    private final NumberService numberService;

    @GetMapping("/api/numbers")
    public ResponseEntity<?> getAll(@AuthenticationPrincipal UserPrincipal principal) {
        GetAllNumbersResult result = numberService.getAllNumbers(principal);

        return new ResponseEntity<>(result, HttpStatus.OK);
    }

    @GetMapping("/api/numbers/{numberId}")
    public ResponseEntity<?> getById(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID numberId) {
        NumberDetails result = numberService.getNumberById(principal, numberId);

        return new ResponseEntity<>(result, HttpStatus.OK);
    }

    @GetMapping("/api/numbers/ratings/by-user")
    public ResponseEntity<?> getRatedNumbers(@AuthenticationPrincipal UserPrincipal principal) {
        GetAllNumbersResult result = numberService.getRatedByUserNumbers(
                principal, principal.userId()
        );

        return new ResponseEntity<>(result, HttpStatus.OK);
    }

    @GetMapping("/api/numbers/by-e164/{e164}")
    public ResponseEntity<?> getByE164(@PathVariable("e164") String e164,
                                       @AuthenticationPrincipal UserPrincipal principal) {
        GetSingleNumberResult result = numberService.getNumberByE164(principal, e164);

        return new ResponseEntity<>(result, HttpStatus.OK);
    }

    @GetMapping("/api/numbers/by-user")
    public ResponseEntity<?> getByUser(@AuthenticationPrincipal UserPrincipal principal) {
        GetAllNumbersResult result = numberService.getNumbersByUser(
                principal,
                principal.userId()
        );

        return new ResponseEntity<>(result, HttpStatus.OK);
    }

    @PostMapping("/api/numbers")
    public ResponseEntity<?> create(
            @Valid @RequestBody AddNumberRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        log.info("/api/numbers: request - {}", request.rawInput());
        AddNumberResult result = numberService.addNumber(request, principal);

        return new ResponseEntity<>(result, HttpStatus.OK);
    }

    // Soft delete ONLY for MODERATOR or ADMIN roles
    @DeleteMapping("/api/numbers/{id}")
    public ResponseEntity<?> softDelete(@PathVariable("id") String id) {
        numberService.softDeleteById(id);

        return ResponseEntity.noContent().build();
    }
}
