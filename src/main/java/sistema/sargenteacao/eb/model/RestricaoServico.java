package sistema.sargenteacao.eb.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.JoinColumn;
// import jakarta.persistence.OneToOne; // Removido
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RestricaoServico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Militar Restrito
    @ManyToOne
    @JoinColumn(name = "militar_id", nullable = false)
    private Militar militar;

    // Serviço Afetado 
    // ** CORRIGIDO: de @OneToOne para @ManyToOne
    // ** CORRIGIDO: de nullable = false para nullable = true
    @ManyToOne 
    @JoinColumn(name = "tipo_servico_id", nullable = true) // Permite nulo para regras globais
    private TipoServico tipoServico;

    // Tipo de Regra: PROIBIDO, UNICO_PERMITIDO, SOMENTE_VERMELHA
    private String tipoRestricao; 
    
    private String motivo;
}