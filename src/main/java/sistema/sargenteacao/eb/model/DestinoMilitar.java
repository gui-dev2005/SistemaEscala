package sistema.sargenteacao.eb.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DestinoMilitar {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Relacionamento com Militar (Muitos Destinos para Um Militar)
    @ManyToOne
    @JoinColumn(name = "militar_id", nullable = false)
    private Militar militar;

    private String tipoDestino; // Ex: Serviço, Folga, Missão, Médico
    private String detalhes;    // Ex: Plantão G4, Dispensa Médica

    @Column(nullable = false)
    private LocalDateTime dataHoraInicioPrevisto; 

    private LocalDateTime dataHoraInicioReal;     // Registrado ao Atestar Início

    @Column(nullable = false)
    private LocalDateTime dataHoraFimPrevisto;    

    private LocalDateTime dataHoraFimReal;        // Registrado ao Atestar Fim

    private String status; // Ex: PENDENTE_INICIO, ATIVO, FINALIZADO

    // Chave opcional para rastreabilidade, se gerado por outra entidade (ex: Escala, Missão)
    private Long idOrigem; 
}