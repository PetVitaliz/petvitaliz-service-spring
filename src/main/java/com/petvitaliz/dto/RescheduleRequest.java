package com.petvitaliz.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RescheduleRequest(
        @JsonProperty("data_consulta") @NotBlank(message = "Informe a nova data") String date,
        @JsonProperty("hora_inicio") @NotBlank(message = "Informe o novo horário") String startTime,
        @JsonProperty("motivo")
        @NotBlank(message = "Informe o motivo (pelo menos 5 caracteres)")
        @Size(min = 5, max = 300, message = "O motivo deve ter entre 5 e 300 caracteres")
        String reason
) {
}
