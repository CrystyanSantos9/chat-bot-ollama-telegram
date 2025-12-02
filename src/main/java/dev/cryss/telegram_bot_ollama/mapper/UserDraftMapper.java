package dev.cryss.telegram_bot_ollama.mapper;

import dev.cryss.telegram_bot_ollama.model.CostDraft;
import dev.cryss.telegram_bot_ollama.service.TempCost;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.stereotype.Component;

@Component
@Mapper(componentModel = "spring", builder = @Builder(disableBuilder = true))
public interface UserDraftMapper {
    @Mapping (target = "createdAt", expression = "java(java.time.LocalDate.now())")
    CostDraft toCostDraft(TempCost userDraft);
}
