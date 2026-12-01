package com.petvitaliz.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petvitaliz.dto.MedicalRecordRequest;
import com.petvitaliz.dto.MedicalRecordResponse;
import com.petvitaliz.dto.OccurrenceRequest;
import com.petvitaliz.dto.OccurrenceResponse;
import com.petvitaliz.entity.Appointment;
import com.petvitaliz.entity.MedicalRecord;
import com.petvitaliz.exception.ApiException;
import com.petvitaliz.repository.AppointmentRepository;
import com.petvitaliz.repository.MedicalRecordRepository;
import com.petvitaliz.util.Texts;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class MedicalRecordService {

    static final String ANTICIPATED = "antecipada";
    static final String RESCHEDULED = "reagendada";
    static final String CANCELLED = "cancelada";

    private static final Set<String> OCCURRENCE_TYPES = Set.of(ANTICIPATED, RESCHEDULED, CANCELLED);
    private static final TypeReference<List<OccurrenceResponse>> OCCURRENCE_LIST = new TypeReference<>() {
    };
    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private final MedicalRecordRepository medicalRecordRepository;
    private final AppointmentRepository appointmentRepository;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<MedicalRecordResponse> listForStaff() {
        return medicalRecordRepository.findAllWithAppointment().stream()
                .map(record -> MedicalRecordResponse.forStaff(record, occurrencesOf(record)))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MedicalRecordResponse> listForOwner(Integer ownerId) {
        return medicalRecordRepository.findAllByOwner(ownerId).stream()
                .map(record -> MedicalRecordResponse.forOwner(record, occurrencesOf(record)))
                .toList();
    }

    @Transactional(readOnly = true)
    public MedicalRecordResponse getForStaff(Integer appointmentId) {
        PersistenceGuard.requirePositiveId(appointmentId, ApiException.badRequest("Id inválido"));
        return medicalRecordRepository.findById(appointmentId)
                .map(record -> MedicalRecordResponse.forStaff(record, occurrencesOf(record)))
                .orElseThrow(() -> ApiException.notFound("Esta consulta ainda não tem prontuário"));
    }

    @Transactional
    public MedicalRecordResponse save(Integer employeeId, String employeeName, Integer appointmentId,
                                      MedicalRecordRequest request) {
        MedicalRecord record = recordOf(ownAppointment(employeeId, appointmentId));
        record.setWeight(Texts.trimToEmpty(request.weight()));
        record.setTemperature(Texts.trimToEmpty(request.temperature()));
        record.setComplaint(Texts.trimToEmpty(request.complaint()));
        record.setPhysicalExam(Texts.trimToEmpty(request.physicalExam()));
        record.setDiagnosis(Texts.trimToEmpty(request.diagnosis()));
        record.setProcedures(Texts.trimToEmpty(request.procedures()));
        record.setPrescription(Texts.trimToEmpty(request.prescription()));
        record.setNotes(Texts.trimToEmpty(request.notes()));
        record.setVeterinarian(employeeName);
        return MedicalRecordResponse.forStaff(touch(record), occurrencesOf(record));
    }

    @Transactional
    public MedicalRecordResponse addOccurrence(Integer employeeId, String employeeName, Integer appointmentId,
                                               OccurrenceRequest request) {
        String type = Texts.trimToEmpty(request.type()).toLowerCase();
        if (!OCCURRENCE_TYPES.contains(type)) {
            throw ApiException.badRequest("Tipo inválido. Use 'antecipada', 'reagendada' ou 'cancelada'");
        }
        MedicalRecord record = recordOf(ownAppointment(employeeId, appointmentId));
        append(record, type, Texts.trimToEmpty(request.reason()), Texts.trimToEmpty(request.detail()), employeeName);
        return MedicalRecordResponse.forStaff(touch(record), occurrencesOf(record));
    }

    @Transactional
    public void recordAnticipation(Appointment appointment, String originalDateTime) {
        MedicalRecord record = recordOf(appointment);
        if (record.getAnticipatedFrom() == null) {
            record.setAnticipatedFrom(originalDateTime);
        }
        touch(record);
    }

    @Transactional
    public void recordOccurrence(Appointment appointment, String type, String reason, String detail, String by) {
        MedicalRecord record = recordOf(appointment);
        append(record, type, reason, detail, by);
        touch(record);
    }

    private Appointment ownAppointment(Integer employeeId, Integer appointmentId) {
        PersistenceGuard.requirePositiveId(appointmentId, ApiException.badRequest("Id inválido"));
        return appointmentRepository.findByIdAndEmployee(appointmentId, employeeId)
                .orElseThrow(() -> ApiException.notFound("Consulta não encontrada"));
    }

    private MedicalRecord recordOf(Appointment appointment) {
        return medicalRecordRepository.findById(appointment.getId()).orElseGet(() -> {
            MedicalRecord record = new MedicalRecord();
            record.setAppointment(appointment);
            return record;
        });
    }

    private MedicalRecord touch(MedicalRecord record) {
        record.setUpdatedAt(LocalDateTime.now(clock).withNano(0));
        return medicalRecordRepository.save(record);
    }

    private void append(MedicalRecord record, String type, String reason, String detail, String by) {
        List<OccurrenceResponse> occurrences = new ArrayList<>(occurrencesOf(record));
        occurrences.add(new OccurrenceResponse(type, reason, detail,
                LocalDateTime.now(clock).format(TIMESTAMP), by));
        try {
            record.setOccurrences(objectMapper.writeValueAsString(occurrences));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not write occurrences", e);
        }
    }

    private List<OccurrenceResponse> occurrencesOf(MedicalRecord record) {
        String json = record.getOccurrences();
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, OCCURRENCE_LIST);
        } catch (JsonProcessingException e) {
            return List.of();
        }
    }
}
