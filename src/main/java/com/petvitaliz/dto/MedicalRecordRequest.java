package com.petvitaliz.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Size;

public record MedicalRecordRequest(
        @JsonProperty("peso") @Size(max = 10, message = "Peso deve ter no máximo 10 caracteres") String weight,
        @JsonProperty("temperatura") @Size(max = 10, message = "Temperatura deve ter no máximo 10 caracteres") String temperature,
        @JsonProperty("queixa") @Size(max = 2000, message = "Queixa deve ter no máximo 2000 caracteres") String complaint,
        @JsonProperty("exame") @Size(max = 2000, message = "Exame físico deve ter no máximo 2000 caracteres") String physicalExam,
        @JsonProperty("diagnostico") @Size(max = 2000, message = "Diagnóstico deve ter no máximo 2000 caracteres") String diagnosis,
        @JsonProperty("procedimentos") @Size(max = 2000, message = "Procedimentos deve ter no máximo 2000 caracteres") String procedures,
        @JsonProperty("prescricao") @Size(max = 2000, message = "Prescrição deve ter no máximo 2000 caracteres") String prescription,
        @JsonProperty("observacoes") @Size(max = 2000, message = "Observações deve ter no máximo 2000 caracteres") String notes
) {
}
