package sistema.sargenteacao.eb.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MilitarCandidatoDTO {
    private Long id;
    private String nomeGuerra;
    private String postoGraduacao;
    private String tipoMilitar; // EV ou EP
    private Double saldoFolgas;
    // Não precisamos de 'disponivel' aqui, a lista só terá os disponíveis
}