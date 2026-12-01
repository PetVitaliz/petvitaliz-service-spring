package com.petvitaliz.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record OccurrenceResponse(
        @JsonProperty("tipo") String type,
        @JsonProperty("motivo") String reason,
        @JsonProperty("detalhe") String detail,
        @JsonProperty("em") String at,
        @JsonProperty("por") String by
) {
}
