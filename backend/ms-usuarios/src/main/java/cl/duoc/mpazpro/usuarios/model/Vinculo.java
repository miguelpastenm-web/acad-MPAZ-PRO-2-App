package cl.duoc.mpazpro.usuarios.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** Relación apoderado-estudiante. El par es único. */
@Entity
@Table(name = "vinculos_apoderado",
        uniqueConstraints = @UniqueConstraint(columnNames = {"apoderadoId", "estudianteId"}))
public class Vinculo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false)
    private Integer apoderadoId;

    @Column(nullable = false)
    private Integer estudianteId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoVinculo estado = EstadoVinculo.PENDIENTE;

    @Column(nullable = false)
    private Long fechaSolicitud;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Integer getApoderadoId() { return apoderadoId; }
    public void setApoderadoId(Integer apoderadoId) { this.apoderadoId = apoderadoId; }
    public Integer getEstudianteId() { return estudianteId; }
    public void setEstudianteId(Integer estudianteId) { this.estudianteId = estudianteId; }
    public EstadoVinculo getEstado() { return estado; }
    public void setEstado(EstadoVinculo estado) { this.estado = estado; }
    public Long getFechaSolicitud() { return fechaSolicitud; }
    public void setFechaSolicitud(Long fechaSolicitud) { this.fechaSolicitud = fechaSolicitud; }
}
