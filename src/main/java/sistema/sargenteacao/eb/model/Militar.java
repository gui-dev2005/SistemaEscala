package sistema.sargenteacao.eb.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDate;
import java.util.List;
import java.util.ArrayList;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Militar {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nomeCompleto;

    @Column(nullable = false, unique = true)
    private String matricula;

    private String nomeGuerra;
    
    private String postoGraduacao;

    // **** CAMPO RESTAURADO (Necessário para o Banco de Dados) ****
    // O usuário não vê isso, mas o banco exige.
    @Column(nullable = false)
    private String tipoMilitar;

    private String situacao; // ATIVO, INATIVO, ETC.
    
    private LocalDate dataNascimento;
    private LocalDate dataIncorporacao;
    private LocalDate dataPromocao;
    
    private String secao;
    
    private LocalDate dataUltimoServico;
    private Double saldoFolgas;

    @ManyToMany(mappedBy = "militaresEscalados", fetch = FetchType.EAGER)
    private List<Missao> missoes = new ArrayList<>();

    @ManyToMany(mappedBy = "militaresEscalados", fetch = FetchType.EAGER)
    private List<Apoio> apoios = new ArrayList<>();
}