package sistema.sargenteacao.eb.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.JoinColumn;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDate;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Ausencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Relacionamento com Militar (Muitas Ausências para Um Militar)
    @ManyToOne
    @JoinColumn(name = "militar_id", nullable = false)
    private Militar militar;

    private LocalDate dataInicio;
    private LocalDate dataFim;
    private String motivo; // Ex: Férias, Luto, Dispensa Médica, Curso
}