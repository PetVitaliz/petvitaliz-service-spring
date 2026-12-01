package com.petvitaliz.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.petvitaliz.entity.Appointment;
import com.petvitaliz.entity.MedicalRecord;
import com.petvitaliz.entity.Pet;
import com.petvitaliz.entity.User;

import java.util.List;

public record MedicalRecordResponse(
        @JsonProperty("id_consulta") Integer appointmentId,
        @JsonProperty("id_pet") Integer petId,
        @JsonProperty("pet") String pet,
        @JsonProperty("tutor") String owner,
        @JsonProperty("data") String date,
        @JsonProperty("hora") String time,
        @JsonProperty("peso") String weight,
        @JsonProperty("temperatura") String temperature,
        @JsonProperty("queixa") String complaint,
        @JsonProperty("exame") @JsonInclude(JsonInclude.Include.NON_NULL) String physicalExam,
        @JsonProperty("diagnostico") String diagnosis,
        @JsonProperty("procedimentos") String procedures,
        @JsonProperty("prescricao") String prescription,
        @JsonProperty("observacoes") String notes,
        @JsonProperty("veterinario") String veterinarian,
        @JsonProperty("atualizado_em") String updatedAt,
        @JsonProperty("antecipada_de") String anticipatedFrom,
        @JsonProperty("ocorrencias") List<OccurrenceResponse> occurrences
) {

    public static MedicalRecordResponse forStaff(MedicalRecord record, List<OccurrenceResponse> occurrences) {
        return of(record, occurrences, text(record.getPhysicalExam()));
    }

    public static MedicalRecordResponse forOwner(MedicalRecord record, List<OccurrenceResponse> occurrences) {
        return of(record, occurrences, null);
    }

    private static MedicalRecordResponse of(MedicalRecord record, List<OccurrenceResponse> occurrences,
                                            String physicalExam) {
        Appointment appointment = record.getAppointment();
        Pet pet = appointment.getPet();
        User owner = pet.getOwner();
        return new MedicalRecordResponse(
                appointment.getId(),
                pet.getId(),
                pet.getName(),
                (text(owner.getFirstName()) + " " + text(owner.getLastName())).trim(),
                appointment.getAppointmentDate().toString(),
                appointment.getStartTime(),
                text(record.getWeight()),
                text(record.getTemperature()),
                text(record.getComplaint()),
                physicalExam,
                text(record.getDiagnosis()),
                text(record.getProcedures()),
                text(record.getPrescription()),
                text(record.getNotes()),
                text(record.getVeterinarian()),
                record.getUpdatedAt().toString(),
                record.getAnticipatedFrom(),
                occurrences);
    }

    private static String text(String value) {
        return value == null ? "" : value;
    }
}
