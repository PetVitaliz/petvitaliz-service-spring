package com.petvitaliz.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "prontuario")
@Getter
@Setter
@NoArgsConstructor
public class MedicalRecord {

    @Id
    @Column(name = "id_consulta")
    private Integer appointmentId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_consulta")
    private Appointment appointment;

    @Column(name = "peso", length = 10)
    private String weight;

    @Column(name = "temperatura", length = 10)
    private String temperature;

    @Column(name = "queixa", length = 2000)
    private String complaint;

    @Column(name = "exame", length = 2000)
    private String physicalExam;

    @Column(name = "diagnostico", length = 2000)
    private String diagnosis;

    @Column(name = "procedimentos", length = 2000)
    private String procedures;

    @Column(name = "prescricao", length = 2000)
    private String prescription;

    @Column(name = "observacoes", length = 2000)
    private String notes;

    @Column(name = "veterinario", length = 120)
    private String veterinarian;

    @Column(name = "antecipada_de", length = 20)
    private String anticipatedFrom;

    @Column(name = "ocorrencias", length = 20000)
    private String occurrences;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime updatedAt;
}
