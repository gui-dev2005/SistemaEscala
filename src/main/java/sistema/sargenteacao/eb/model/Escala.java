package sistema.sargenteacao.eb.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;

@Entity
@Table(name = "escala")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Escala {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "data_servico", nullable = false)
    private LocalDate dataServico;

    // Permitir nulo para marcar como vago
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "militar_id")
    private Militar militar;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tiposervico_id", nullable = false)
    private TipoServico tipoServico;

    private String observacao; // Campo para "(Substituição)", "(Vago por Ausência)", "(Retorno Férias)"
}