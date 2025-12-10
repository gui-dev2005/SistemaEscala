package sistema.sargenteacao.eb.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDate;
import java.util.List;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Apoio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nome; 
    private Integer quantidadeRequerida; 

    private LocalDate dataInicio; 
    private LocalDate dataFim; // Período do apoio

    @ManyToMany 
    @JoinTable(
        name = "apoio_militar",
        joinColumns = @JoinColumn(name = "apoio_id"),
        inverseJoinColumns = @JoinColumn(name = "militar_id")
    )
    private List<Militar> militaresEscalados;
    
    private String status; // Ex: Ativo, Futuro, Concluído
}