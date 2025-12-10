package sistema.sargenteacao.eb.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.util.List;
import java.util.ArrayList;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TipoServico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nome;
    
    private Integer quantidadeDiariaRequerida;
    
    // Valores possíveis: "ANTIGO_PREFERENCIALMENTE" ou "MODERNO_PREFERENCIALMENTE"
    private String regraEscalacao; 
    
    private boolean permiteTroca;
    private boolean permiteCompra;

    // Relação: Quem concorre a este serviço?
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
        name = "servico_militares_elegiveis",
        joinColumns = @JoinColumn(name = "tipo_servico_id"),
        inverseJoinColumns = @JoinColumn(name = "militar_id")
    )
    private List<Militar> militaresElegiveis = new ArrayList<>();
}