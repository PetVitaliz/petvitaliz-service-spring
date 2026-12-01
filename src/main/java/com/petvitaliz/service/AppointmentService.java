package com.petvitaliz.service;

import com.petvitaliz.dto.AppointmentRequest;
import com.petvitaliz.dto.AppointmentResponse;
import com.petvitaliz.dto.AppointmentStatusRequest;
import com.petvitaliz.dto.AvailabilityResponse;
import com.petvitaliz.entity.Appointment;
import com.petvitaliz.entity.Employee;
import com.petvitaliz.entity.Pet;
import com.petvitaliz.enums.AppointmentStatus;
import com.petvitaliz.enums.EmployeeSpecialty;
import com.petvitaliz.exception.ApiException;
import com.petvitaliz.repository.AppointmentRepository;
import com.petvitaliz.repository.EmployeeRepository;
import com.petvitaliz.repository.PetRepository;
import com.petvitaliz.util.TimeParser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

@Service
@RequiredArgsConstructor
public class AppointmentService {

    private static final String NO_PROFESSIONAL =
            "Nenhum profissional disponivel no momento, desculpe a inconveniencia";
    private static final String SLOT_TAKEN = "Este horrario ja possui uma consulta ativa";
    private static final List<AppointmentStatus> CLOSED =
            List.of(AppointmentStatus.FINISHED, AppointmentStatus.CANCELLED);

    private final AppointmentRepository appointmentRepository;
    private final EmployeeRepository employeeRepository;
    private final PetRepository petRepository;
    private final Clock clock;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void schedule(Integer ownerId, AppointmentRequest request) {
        book(request, () -> petRepository.findByIdAndOwnerIdForUpdate(request.petId(), ownerId));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void scheduleAsAdmin(AppointmentRequest request) {
        book(request, () -> petRepository.findByIdForUpdate(request.petId()));
    }

    private void book(AppointmentRequest request, Supplier<Optional<Pet>> petLookup) {
        EmployeeSpecialty specialty = AppointmentRules.service(request.service());
        LocalDate date = AppointmentRules.date(request.date());
        String startTime = AppointmentRules.startTime(request.startTime());
        AppointmentRules.requireFuture(date, startTime, LocalDateTime.now(clock));
        String notes = AppointmentRules.notes(request.notes());

        Pet pet = petLookup.get().orElseThrow(() -> ApiException.notFound("Pet não encontrado"));

        if (appointmentRepository.existsOpenForPetAt(pet.getId(), date, startTime, CLOSED)) {
            throw ApiException.conflict("Seu pet já possui um agendamento neste horário.");
        }

        Employee employee = reserveEmployee(specialty, date, startTime, null);

        Appointment appointment = new Appointment();
        appointment.setPet(pet);
        appointment.setEmployee(employee);
        appointment.setAppointmentDate(date);
        appointment.setStartTime(startTime);
        appointment.setEndTime(AppointmentRules.endTime(startTime));
        appointment.setStatus(AppointmentStatus.WAITING);
        appointment.setNotes(notes);
        appointmentRepository.save(appointment);
    }

    @Transactional(readOnly = true)
    public AvailabilityResponse availability(String service, String dateText) {
        EmployeeSpecialty specialty = AppointmentRules.service(service);
        LocalDate date = AppointmentRules.date(dateText);
        List<Integer> candidateIds = availableEmployeeIds(specialty);

        List<String> unavailable = List.of();
        if (!candidateIds.isEmpty()) {
            List<Object[]> schedules = appointmentRepository.findSchedulesOfDay(
                    date, candidateIds, AppointmentStatus.CANCELLED);
            unavailable = AppointmentRules.slotsOfDay().stream()
                    .filter(slot -> busyEmployees(schedules, slot, AppointmentRules.endTime(slot)) >= candidateIds.size())
                    .toList();
        }

        return new AvailabilityResponse(date.toString(), specialty.getDbValue(), candidateIds.size(), unavailable);
    }

    private static long busyEmployees(List<Object[]> schedules, String startTime, String endTime) {
        return schedules.stream()
                .filter(row -> overlaps(normalize((String) row[1]), normalize((String) row[2]), startTime, endTime))
                .map(row -> row[0])
                .distinct()
                .count();
    }

    private static boolean overlaps(String busyStart, String busyEnd, String startTime, String endTime) {
        return busyStart.compareTo(endTime) < 0 && busyEnd.compareTo(startTime) > 0;
    }

    private static String normalize(String time) {
        return TimeParser.parse(time).map(TimeParser::format).orElse(time == null ? "" : time);
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> list(Integer ownerId) {
        List<AppointmentResponse> appointments = appointmentRepository.findAllByOwner(ownerId).stream()
                .map(AppointmentResponse::forOwner)
                .toList();
        if (appointments.isEmpty()) {
            throw ApiException.notFound("Você não possui nenhuma consulta");
        }
        return appointments;
    }

    @Transactional
    public void cancel(Integer ownerId, Integer appointmentId) {
        remove(appointmentRepository.findByIdAndOwner(appointmentId, ownerId));
    }

    @Transactional
    public void cancelAsAdmin(Integer appointmentId) {
        remove(appointmentRepository.findById(appointmentId));
    }

    @Transactional
    public void updateStatusAsAdmin(Integer appointmentId, AppointmentStatusRequest request) {
        AppointmentStatus target = AppointmentRules.adminTargetStatus(request.newStatus());
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> ApiException.notFound("Consulta não encontrada"));
        AppointmentRules.requireNotFinished(appointment);
        appointment.setStatus(target);
        if (target == AppointmentStatus.CANCELLED) {
            employeeRepository.releaseWorkload(appointment.getEmployeeId(), Employee.MAX_WORKLOAD);
        }
    }

    private void remove(Optional<Appointment> found) {
        Appointment appointment = found.orElseThrow(() -> ApiException.notFound("Agendamento não encontrado."));

        if (appointment.getStatus() == AppointmentStatus.FINISHED) {
            throw ApiException.conflict("Consultas finalizadas não podem ser canceladas");
        }
        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            throw ApiException.conflict("Esta consulta já foi cancelada");
        }

        appointmentRepository.delete(appointment);
        employeeRepository.releaseWorkload(appointment.getEmployeeId(), Employee.MAX_WORKLOAD);
    }

    @Transactional
    public void reschedule(Appointment appointment, String dateText, String startTimeText) {
        AppointmentRules.requireNotFinished(appointment);
        if (appointment.getStatus() != AppointmentStatus.WAITING) {
            throw ApiException.badRequest("Só é possível reagendar consultas em espera");
        }
        LocalDate date = AppointmentRules.date(dateText);
        String startTime = AppointmentRules.startTime(startTimeText);
        AppointmentRules.requireFuture(date, startTime, LocalDateTime.now(clock));
        if (date.equals(appointment.getAppointmentDate()) && startTime.equals(appointment.getStartTime())) {
            throw ApiException.badRequest("Escolha um dia ou horário diferente do atual");
        }
        if (appointmentRepository.existsOpenForPetAt(appointment.getPetId(), date, startTime, CLOSED)) {
            throw ApiException.conflict("Seu pet já possui um agendamento neste horário.");
        }

        String endTime = AppointmentRules.endTime(startTime);
        Integer currentId = appointment.getEmployeeId();
        boolean currentIsFree = appointmentRepository.findBusyEmployeeIds(date, startTime, endTime,
                List.of(currentId), AppointmentStatus.CANCELLED, appointment.getId()).isEmpty();
        if (!currentIsFree) {
            Employee replacement = reserveEmployee(
                    appointment.getEmployee().getSpecialty(), date, startTime, appointment.getId());
            employeeRepository.releaseWorkload(currentId, Employee.MAX_WORKLOAD);
            appointment.setEmployee(replacement);
            appointment.setEmployeeId(replacement.getId());
        }
        appointment.setAppointmentDate(date);
        appointment.setStartTime(startTime);
        appointment.setEndTime(endTime);
    }

    @Transactional
    public void cancelOverdue() {
        appointmentRepository.cancelOpenBefore(LocalDate.now(clock),
                List.of(AppointmentStatus.WAITING, AppointmentStatus.IN_PROGRESS), AppointmentStatus.CANCELLED);
    }

    private Employee reserveEmployee(EmployeeSpecialty specialty, LocalDate date, String startTime, Integer ignoredId) {
        List<Integer> candidateIds = availableEmployeeIds(specialty);
        if (candidateIds.isEmpty()) {
            throw ApiException.notFound(NO_PROFESSIONAL);
        }

        String endTime = AppointmentRules.endTime(startTime);
        Set<Integer> busyIds = new HashSet<>(appointmentRepository.findBusyEmployeeIds(
                date, startTime, endTime, candidateIds, AppointmentStatus.CANCELLED, ignoredId));
        List<Integer> freeIds = candidateIds.stream().filter(id -> !busyIds.contains(id)).toList();
        if (freeIds.isEmpty()) {
            throw ApiException.conflict(SLOT_TAKEN);
        }

        Integer chosenId = freeIds.get(ThreadLocalRandom.current().nextInt(freeIds.size()));
        Employee employee = employeeRepository.findByIdForUpdate(chosenId)
                .orElseThrow(() -> ApiException.notFound(NO_PROFESSIONAL));

        if (!appointmentRepository.findBusyEmployeeIds(date, startTime, endTime, List.of(chosenId),
                AppointmentStatus.CANCELLED, ignoredId).isEmpty()) {
            throw ApiException.conflict(SLOT_TAKEN);
        }
        if (employeeRepository.reserveWorkload(chosenId) == 0) {
            throw ApiException.notFound(NO_PROFESSIONAL);
        }
        return employee;
    }

    private List<Integer> availableEmployeeIds(EmployeeSpecialty specialty) {
        return employeeRepository.findBySpecialtyAndActiveTrueAndWorkloadGreaterThan(specialty, 0).stream()
                .map(Employee::getId)
                .toList();
    }
}
