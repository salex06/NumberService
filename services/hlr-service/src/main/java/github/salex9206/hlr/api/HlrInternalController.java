package github.salex9206.hlr.api;

import github.salex9206.hlr.api.dto.LookupRequest;
import github.salex9206.hlr.api.dto.LookupResponse;
import github.salex9206.hlr.service.HlrLookupService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/internal/hlr")
@RequiredArgsConstructor
public class HlrInternalController {

    private final HlrLookupService hlrLookupService;

    @PostMapping("/lookup")
    public ResponseEntity<LookupResponse> lookup(@RequestBody @Valid LookupRequest request) {
        return ResponseEntity.ok(hlrLookupService.lookup(request));
    }
}