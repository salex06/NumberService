package github.salex9206.number.service;

import github.salex9206.number.api.dto.tag.CreateTagRequest;
import github.salex9206.number.api.dto.tag.SetTagsRequest;
import github.salex9206.number.api.dto.tag.TagResponse;
import github.salex9206.number.api.dto.tag.UpdateTagRequest;
import github.salex9206.number.domain.NumberTag;
import github.salex9206.number.domain.NumberTagId;
import github.salex9206.number.domain.Tag;
import github.salex9206.number.exception.TagCodeConflictException;
import github.salex9206.number.exception.TagNotFoundException;
import github.salex9206.number.exception.UnknownTagException;
import github.salex9206.number.repository.NumberTagRepository;
import github.salex9206.number.repository.TagRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class TagService {

    private final TagRepository tagRepository;
    private final NumberTagRepository numberTagRepository;

    /* ---------- READ ---------- */

    @Transactional(readOnly = true)
    public List<TagResponse> getAll() {
        return tagRepository.findAllByOrderByCodeAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<String> getNumberTagCodes(UUID numberId) {
        return numberTagRepository.findTagCodesByNumberId(numberId);
    }

    /* ---------- CREATE ---------- */

    @Transactional
    public TagResponse create(CreateTagRequest req) {
        String code = req.code().trim().toUpperCase();
        if (tagRepository.existsByCode(code)) {
            throw new TagCodeConflictException(code);
        }
        Tag tag = Tag.builder()
                .id(UUID.randomUUID())
                .code(code)
                .label(req.label().trim())
                .weight(req.weight())
                .build();
        tagRepository.save(tag);
        return toResponse(tag);
    }

    /* ---------- UPDATE ---------- */

    @Transactional
    public TagResponse update(UUID id, UpdateTagRequest req) {
        Tag tag = tagRepository.findById(id)
                .orElseThrow(() -> new TagNotFoundException(id));

        boolean weightChanged = tag.getWeight() != req.weight();
        tag.setLabel(req.label().trim());
        tag.setWeight(req.weight());
        tagRepository.save(tag);

        if (weightChanged) {
           // TODO: пересчёт рейтинга
        }
        return toResponse(tag);
    }

    /* ---------- DELETE ---------- */

    @Transactional
    public void delete(UUID id) {
        Tag tag = tagRepository.findById(id)
                .orElseThrow(() -> new TagNotFoundException(id));

        List<UUID> affectedNumbers = numberTagRepository.findNumberIdsByTagId(id);

        tagRepository.delete(tag);   // number_tags каскадно удалятся (ON DELETE CASCADE)

        if (!affectedNumbers.isEmpty()) {
           // TODO пересчёт рейтинга
        }
    }

    /* ---------- SET TAGS FOR NUMBER (PUT-семантика) ---------- */

    @Transactional
    public void setNumberTags(UUID numberId, SetTagsRequest req, UUID actorId) {
        // 1. Валидация: все коды должны существовать
        Set<String> requestedCodes = req.codes().stream()
                .map(String::trim).map(String::toUpperCase)
                .collect(Collectors.toSet());
        List<Tag> tags = tagRepository.findByCodeIn(requestedCodes);
        if (tags.size() != requestedCodes.size()) {
            Set<String> found = tags.stream().map(Tag::getCode).collect(Collectors.toSet());
            Set<String> unknown = requestedCodes.stream()
                    .filter(c -> !found.contains(c)).collect(Collectors.toSet());
            throw new UnknownTagException(unknown);
        }

        // 2. Полная замена: DELETE старых, INSERT новых
        numberTagRepository.deleteByNumberId(numberId);
        for (Tag tag : tags) {
            numberTagRepository.save(NumberTag.builder()
                    .id(new NumberTagId(numberId, tag.getId()))
                    .assignedBy(actorId)
                    .build());
        }

        // 3. Событие

        // 4. Пересчёт рейтинга (после коммита, чтобы репозиторий видел новые теги)
       // events.publishEvent(new NumberTagsChangedEvent(numberId));
    }

    /* ---------- helpers ---------- */

    private TagResponse toResponse(Tag t) {
        return new TagResponse(t.getId(), t.getCode(), t.getLabel(), t.getWeight());
    }
}
