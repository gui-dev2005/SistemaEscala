package sistema.sargenteacao.eb.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDate;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Table(uniqueConstraints = {
    @UniqueConstraint(columnNames = {"militar_id", "missaoNome"}) 
})
public class MissaoHistorico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "militar_id", nullable = false)
    private Militar militar;

    @Column(nullable = false)
    private String missaoNome; // Ex: "Operação X"

    @Column(nullable = false)
    private LocalDate ultimaData; // Data do fim da última missão desse tipo
}