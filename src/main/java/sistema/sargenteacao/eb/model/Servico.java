package sistema.sargenteacao.eb.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "servicos_rotineiros") 
public class Servico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Nome do serviço (Guarda, PCP, etc.)
    @Column(nullable = false, unique = true)
    private String nome; 
    
    // Quantidade de militares requerida por este serviço
    private Integer quantidadeRequerida;
}