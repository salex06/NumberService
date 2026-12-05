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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

@Service
@RequiredArgsConstructor
@Slf4j
public class NumberService {
    private final PhoneNumberRepository phoneNumberRepository;
    private final PhoneNumberRatingRepository phoneNumberRatingRepository;
    private final PhoneNumberNormalizer phoneNumberNormalizer;
    private final NumberTagRepository numberTagRepository;

    private final TransactionTemplate transactionTemplate;

    public GetAllNumbersResult getAllNumbers(/*TODO: UserPrincipal principal*/) {
        var numbers = phoneNumberRepository.findAllByStatusNotIn(List.of(PhoneNumber.NumberStatus.DELETED));

        List<NumberDetails> details = new ArrayList<>();
        numbers.forEach(number -> {
            details.add(NumberDetailsConverter.toDetails(
                    number,
                    numberTagRepository.findTagLabelsByNumberId(number.getId())
            ));
        });

        return GetAllNumbersResult.builder()
                .numberCount(details.size())
                .numbers(details)
                .build();
    }

    public GetAllNumbersResult getRatedByUserNumbers(UUID userId) {
        var rates = phoneNumberRatingRepository.findByUserId(userId);

        List<NumberDetails> details = rates
                .stream()
                .map(rate -> {
                    UUID numberId = rate.getNumberId();
                    var number = phoneNumberRepository.findById(numberId).orElseThrow(
                            () -> new NumberNotFoundException("Номер не найден")
                    );
                    return NumberDetailsConverter.toDetails(
                            number,
                            numberTagRepository.findTagLabelsByNumberId(number.getId())
                    );
                })
                .toList();

        return GetAllNumbersResult.builder()
                .numberCount(details.size())
                .numbers(details)
                .build();
    }

    public GetAllNumbersResult getNumbersByUser(UUID userId) {
        var numbers = phoneNumberRepository.findAllByCreatedByAndStatusNotIn(
                userId,  List.of(PhoneNumber.NumberStatus.DELETED)
        );

        List<NumberDetails> details = new ArrayList<>();
        numbers.forEach(number -> {
            details.add(NumberDetailsConverter.toDetails(
                    number,
                    numberTagRepository.findTagLabelsByNumberId(number.getId())
            ));
        });

        return GetAllNumbersResult.builder()
                .numberCount(details.size())
                .numbers(details)
                .build();
    }

    public AddNumberResult addNumber(AddNumberRequest request, UserPrincipal principal) {
        ParsedNumber parsed = phoneNumberNormalizer.normalize(request.rawInput());

        log.info("addNumber - parsed");
        var existing = phoneNumberRepository.findByE164NumberAndStatusNot(parsed.getE164(), PhoneNumber.NumberStatus.DELETED);
        if (existing.isPresent()) {
            // TODO: return existing entry
            return AddNumberResult.alreadyExists(null);
        }

        PhoneNumber created = transactionTemplate.execute(status -> {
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
                    .currentVerdict(VerdictStatus.UNKNOWN)
                    .status(PhoneNumber.NumberStatus.PENDING_HLR)
                    .createdBy(principal.userId())
                    .build();

            phoneNumberRepository.save(number);

            return number;
        });

        // TODO: hlr lookup

        // TODO: hlr update


        return AddNumberResult.created(NumberDetailsConverter.toDetails(created, List.of()));
    }

    public GetSingleNumberResult getNumberByE164(String e164) {
        var phoneNumber = phoneNumberRepository.findByE164Number(e164).orElseThrow(
                () -> new NumberNotFoundException(
                        String.format("Not found number with e164=%s", e164)
                )
        );

        return new GetSingleNumberResult(NumberDetailsConverter.toDetails(
                phoneNumber,
                numberTagRepository.findTagLabelsByNumberId(phoneNumber.getId())
        ));
    }

    public void softDeleteById(String id) {
        Supplier<? extends RuntimeException> notFoundException = () -> new NumberNotFoundException(
                String.format("Not found number with id=%s", id)
        );

        // Extract UUID
        UUID uuid;
        try {
            uuid = UUID.fromString(id);
        } catch (IllegalArgumentException ex) {
            throw notFoundException.get();
        }

        // Find phone number
        var phoneNumber = phoneNumberRepository.findById(uuid).orElseThrow(notFoundException);

        // Update phone number
        phoneNumber.setStatus(PhoneNumber.NumberStatus.DELETED);
        phoneNumberRepository.save(phoneNumber);
    }

    public NumberDetails getNumberById(UUID currentUserId, String displayName, UUID numberId) {
        var phone = phoneNumberRepository.findById(numberId).orElseThrow(
                () -> new NumberNotFoundException("Номер не найден")
        );

        var myRating = phoneNumberRatingRepository.findByUserIdAndNumberId(currentUserId, numberId);

        var commonInfo = NumberSummary.builder()
                .id(numberId.toString())
                .e164(phone.getE164Number())
                .numberType(phone.getNumberType().toString())
                .countryCode(phone.getCountryCode())
                .regionCode(phone.getRegionCode())
                .createdBy(phone.getCreatedBy().toString())
                .createdByDisplayName(displayName)
                .createdAt(phone.getCreatedAt().toString())
                .verdict(phone.getCurrentVerdict().toString())
                .averageRating(phone.getRatingsCount() == 0 ? 0 : 1.0 * phone.getRatingSum() / phone.getRatingsCount())
                .ratingCount(phone.getRatingsCount())
                .myRating(myRating.isPresent() ? myRating.get().getScore() : 0)
                .tags(numberTagRepository.findTagLabelsByNumberId(numberId))
                .build();

        var hlr = HlrInfo.builder()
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

        var score = ScoreInfo.builder()
                .score(0)
                .verdict("NEUTRAL")
                .factors(new HashMap<>())
                .calculatedAt("TODO")
                .build();

        return NumberDetails.builder()
                .commonInfo(commonInfo)
                .hlrInfo(hlr)
                .scoreInfo(score)
                .build();
    }
}
