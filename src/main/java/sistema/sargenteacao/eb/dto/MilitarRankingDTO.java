package sistema.sargenteacao.eb.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MilitarRankingDTO {
    private Long id;
    private String nomeGuerra;
    private String postoGraduacao;
    private LocalDate ultimaDataApoio;
    private long diasDeFolga; 
    private boolean semApoioAnterior;
    
    // --- NOVOS CAMPOS ---
    private boolean bloqueado; // Se true, aparece em vermelho/desabilitado
    private String motivoBloqueio; // Ex: "Escalado no dia 02/12"
}