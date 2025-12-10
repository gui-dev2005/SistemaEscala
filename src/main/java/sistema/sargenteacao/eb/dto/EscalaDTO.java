package sistema.sargenteacao.eb.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EscalaDTO {

    private List<Long> servicosSelecionadosIds;
    private String periodoDescricao;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dataInicio;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dataFim;
    
    private Map<LocalDate, Map<String, List<MilitarEscaladoDTO>>> escalaCompleta;
    
    private Set<LocalDate> holidays;
    
    // **** NOVO CAMPO ****
    // Mapeia "yyyy-MM-dd" -> Boolean (true = Vermelha, false = Preta)
    private Map<String, Boolean> manualVermelha;

    @Data
    @AllArgsConstructor
    public static class MilitarEscaladoDTO {
        private String nomeGuerra;
        private String observacao;
        private Long escalaId; 
    }
}