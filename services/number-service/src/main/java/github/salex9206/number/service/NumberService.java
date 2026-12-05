package github.salex9206.number.service;

import github.salex9206.number.api.dto.*;
import github.salex9206.number.domain.ParsedNumber;
import github.salex9206.number.domain.PhoneNumber;
import github.salex9206.number.domain.PhoneNumberRating;
import github.salex9206.number.domain.enums.VerdictStatus;
import github.salex9206.number.exception.NumberNotFoundException;
import github.salex9206.number.repository.NumberTagRepository;
import github.salex9206.number.repository.PhoneNumberRatingRepository;
import github.salex9206.number.repository.PhoneNumberRepository;
import github.salex9206.number.utils.PhoneNumberNormalizer;
import github.salex9206.number.utils.converter.NumberDetailsConverter;
import github.salex9206.shared.auth.principal.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.*;
import java.util.function.Supplier;

@Service
@RequiredArgsConstructor
@Slf4j
public class NumberService {
    private final PhoneNumberRepository phoneNumberRepository;
    private final PhoneNumberRatingRepository phoneNumberRatingRepository;
    private final PhoneNumberNormalizer phoneNumberNormalizer;
    private final NumberTagRepository numberTagRepository;

    public GetAllNumbersResult getAllNumbers(UserPrincipal principal) {
        // 1. Get all not deleted numbers
        var numbers = phoneNumberRepository.findAllByStatusNotIn(List.of(PhoneNumber.NumberStatus.DELETED));

        // 2. Convert to Number Details
        List<NumberDetails> details = new ArrayList<>(numbers.stream()
                .map(number -> toDetails(number, principal))
                .toList());

        // 3. Convert to result DTO
        return GetAllNumbersResult.builder()
                .numberCount(details.size())
                .numbers(details)
                .build();
    }

    public NumberDetails getNumberById(UserPrincipal principal, UUID numberId) {
        // 1. Get number
        var phone = phoneNumberRepository.findById(numberId).orElseThrow(
                () -> new NumberNotFoundException("Номер не найден")
        );

        // 2. Convert to result DTO
        return toDetails(phone, principal);
    }

    public GetSingleNumberResult getNumberByE164(UserPrincipal principal, String e164) {
        // 1. Get number
        var phoneNumber = phoneNumberRepository.findByE164Number(e164).orElseThrow(
                () -> new NumberNotFoundException("Номер не найден")
        );

        // 2. Convert to result DTO
        return new GetSingleNumberResult(toDetails(phoneNumber, principal));
    }

    public GetAllNumbersResult getNumbersByUser(UserPrincipal principal, UUID userId) {
        // 1. Get all not deleted numbers
        var numbers = phoneNumberRepository.findAllByCreatedByAndStatusNotIn(
                userId, List.of(PhoneNumber.NumberStatus.DELETED)
        );

        // 2. Convert to Number Details
        List<NumberDetails> details = new ArrayList<>(numbers.stream()
                .map(number -> toDetails(number, principal))
                .toList());

        // 3. Convert to result DTO
        return GetAllNumbersResult.builder()
                .numberCount(details.size())
                .numbers(details)
                .build();
    }

    public GetAllNumbersResult getRatedByUserNumbers(UserPrincipal principal, UUID userId) {
        // 1. Get user ratings
        var rates = phoneNumberRatingRepository.findByUserId(userId);

        // 2. Convert to Number Details
        List<NumberDetails> details = rates
                .stream()
                .map(rate -> phoneNumberRepository.findById(rate.getNumberId()).orElseThrow(
                        () -> new NumberNotFoundException("Номер не найден")
                ))
                .map(number -> toDetails(number, principal))
                .toList();

        // 3. Convert to result DTO
        return GetAllNumbersResult.builder()
                .numberCount(details.size())
                .numbers(details)
                .build();
    }

    public AddNumberResult addNumber(AddNumberRequest request, UserPrincipal principal) {
        // 1. Parse Number
        ParsedNumber parsed = phoneNumberNormalizer.normalize(request.rawInput());

        // 2. Check number exists
        var existing = phoneNumberRepository.findByE164NumberAndStatusNot(parsed.getE164(), PhoneNumber.NumberStatus.DELETED);
        if (existing.isPresent()) {
            var number = existing.get();

            // 2.1 Convert to result DTO
            return AddNumberResult.alreadyExists(toDetails(number, principal));
        }

        // 3. Create Number
        PhoneNumber number = PhoneNumber.builder()
                .id(UUID.randomUUID())
                .e164Number(parsed.getE164())
                .countryCode(parsed.getCountryCode())
                .nationalDestinationCode("todo")
                .subscriberNumber("todo")
                .rawNumber(request.rawInput())
                .numberType(parsed.getType())
                .regionCode(parsed.getRegion())
                .originalCarrier("todo")
                .currentCarrier("todo")
                .ported(false)
                .ratingSum(0L).ratingsCount(0).commentsCount(0)
                .currentScore((short) 0)
                .currentVerdict(VerdictStatus.NEUTRAL)
                .status(PhoneNumber.NumberStatus.PENDING_HLR)
                .createdBy(principal.userId())
                .build();

        // 4. Save Number
        phoneNumberRepository.save(number);

        // TODO: hlr lookup

        // TODO: hlr update

        // 6. Convert to result DTO
        return AddNumberResult.created(toDetails(number, principal));
    }

    public void softDeleteById(String id) {
        // 0. Universal exception
        Supplier<? extends RuntimeException> notFoundException = () -> new NumberNotFoundException(
                String.format("Not found number with id=%s", id)
        );

        // 1. Extract Number UUID
        UUID uuid;
        try {
            uuid = UUID.fromString(id);
        } catch (IllegalArgumentException ex) {
            throw notFoundException.get();
        }

        // 2. Find phone number
        var phoneNumber = phoneNumberRepository.findById(uuid).orElseThrow(notFoundException);

        // 3. Update phone number
        phoneNumber.setStatus(PhoneNumber.NumberStatus.DELETED);
        phoneNumberRepository.save(phoneNumber);
    }

    private NumberDetails toDetails(PhoneNumber n, UserPrincipal principal) {
        var ownRating = principal == null
                ? 0
                : phoneNumberRatingRepository.findByUserIdAndNumberId(
                    principal.userId(),
                    n.getId()
                ).orElse(PhoneNumberRating.builder().score((short)0).build()).getScore();

        HlrInfo hlr = HlrInfo.builder()
                .liveStatus("LIVE") // TODO
                .mcc("TODO")
                .mnc("TODO")
                .currentNetwork("TODO")
                .originalNetwork("TODO")
                .isPorted(false)
                .isRoaming(false)
                .roamingCountry("TODO")
                .location("TODO")
                .fetchedAt("TODO")
                .build();

        ScoreInfo scoreInfo = ScoreInfo.builder()
                .score(n.getCurrentScore() == null ? 0 : n.getCurrentScore())
                .verdict(n.getCurrentVerdict().toString())
                .factors(new HashMap<>())
                .calculatedAt("TODO")
                .build();

        NumberSummary summary = NumberSummary.builder()
                .id(String.valueOf(n.getId()))
                .e164(n.getE164Number())
                .numberType(n.getNumberType().toString())
                .countryCode(n.getCountryCode())
                .regionCode(n.getRegionCode())
                .currentCarrier(n.getCurrentCarrier())
                .createdBy(n.getCreatedBy().toString())
                .createdByDisplayName("")
                .createdAt(n.getCreatedAt() == null ? null : n.getCreatedAt().toString())
                .verdict(n.getCurrentVerdict().toString())

                .averageRating(n.getRatingsCount() == 0 ? 0 : 1.0 * n.getRatingSum() / n.getRatingsCount())
                .ratingCount(n.getRatingsCount())
                .myRating(ownRating)

                .tags(numberTagRepository.findTagLabelsByNumberId(n.getId()))

                .build();

        return NumberDetails.builder()
                .commonInfo(summary)
                .hlrInfo(hlr)
                .scoreInfo(scoreInfo)
                .build();
    }
}
