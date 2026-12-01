package com.petvitaliz.repository;

import com.petvitaliz.entity.MedicalRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MedicalRecordRepository extends JpaRepository<MedicalRecord, Integer> {

    @Query("select r from MedicalRecord r join fetch r.appointment a join fetch a.pet p join fetch p.owner "
            + "order by a.appointmentDate desc, a.startTime desc")
    List<MedicalRecord> findAllWithAppointment();

    @Query("select r from MedicalRecord r join fetch r.appointment a join fetch a.pet p join fetch p.owner "
            + "where p.owner.id = :ownerId order by a.appointmentDate desc, a.startTime desc")
    List<MedicalRecord> findAllByOwner(@Param("ownerId") Integer ownerId);
}
