package github.salex9206.number.api;

import github.salex9206.number.api.dto.*;
import github.salex9206.number.domain.PhoneNumber;
import github.salex9206.number.domain.enums.VerdictStatus;
import github.salex9206.number.service.NumberSearchQuery;
import github.salex9206.number.service.NumberSearchService;
import github.salex9206.number.service.NumberService;
import github.salex9206.number.service.SortSpec;
import github.salex9206.number.service.cursor.NumberCursor;
import github.salex9206.shared.auth.principal.UserPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequiredArgsConstructor
public class NumberController {
    private final NumberService numberService;
    private final NumberSearchService numberSearchService;

    @GetMapping("/api/numbers")
    public ResponseEntity<?> getAll(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String verdicts,
            @RequestParam(required = false) BigDecimal ratingMin,
            @RequestParam(required = false) BigDecimal ratingMax,
            @RequestParam(required = false) String types,
            @RequestParam(required = false) String country,
            @RequestParam(required = false) String tags,
            @RequestParam(defaultValue = "score:desc") String sort,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int limit,
            @RequestParam(required = false) String cursor
    ) {
        NumberSearchQuery query = new NumberSearchQuery(
                search,
                parseVerdicts(verdicts),
                ratingMin, ratingMax,
                parseTypes(types),
                country,
                parseCsv(tags),
                SortSpec.fromString(sort),
                limit,
                NumberCursor.decode(cursor)
        );

        return ResponseEntity.ok(numberSearchService.search(query, principal));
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
        AddNumberResult result = numberService.addNumber(request, principal);

        return new ResponseEntity<>(result, HttpStatus.OK);
    }

    // Soft delete ONLY for MODERATOR or ADMIN roles
    @DeleteMapping("/api/numbers/{id}")
    public ResponseEntity<?> softDelete(@PathVariable("id") String id) {
        numberService.softDeleteById(id);

        return ResponseEntity.noContent().build();
    }

    private Set<VerdictStatus> parseVerdicts(String csv) {
        if (csv == null || csv.isBlank()) return Set.of();
        return Arrays.stream(csv.split(","))
                .map(String::trim).filter(s -> !s.isEmpty())
                .map(VerdictStatus::valueOf)
                .collect(Collectors.toSet());
    }

    private Set<PhoneNumber.NumberType> parseTypes(String csv) {
        if (csv == null || csv.isBlank()) return Set.of();
        return Arrays.stream(csv.split(","))
                .map(String::trim).filter(s -> !s.isEmpty())
                .map(PhoneNumber.NumberType::valueOf)
                .collect(Collectors.toSet());
    }

    private Set<String> parseCsv(String csv) {
        if (csv == null || csv.isBlank()) return Set.of();
        return Arrays.stream(csv.split(","))
                .map(String::trim).filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
    }
}
