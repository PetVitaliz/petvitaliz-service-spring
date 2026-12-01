package com.petvitaliz.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record OccurrenceRequest(
        @JsonProperty("tipo") @NotBlank(message = "Informe o tipo da ocorrência") String type,
        @JsonProperty("motivo")
        @NotBlank(message = "Informe o motivo (pelo menos 5 caracteres)")
        @Size(min = 5, max = 300, message = "O motivo deve ter entre 5 e 300 caracteres")
        String reason,
        @JsonProperty("detalhe") @Size(max = 300, message = "O detalhe deve ter no máximo 300 caracteres") String detail
) {
}
