package sistema.sargenteacao.eb.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApoioEditDTO {

    // Dados básicos do apoio para exibir no cabeçalho do modal
    private Long id;
    private String nome;
    private LocalDate dataInicio;
    private Integer quantidadeRequerida;

    // Lista de IDs dos militares atualmente escalados (para pré-seleção)
    private List<Long> atuaisIds;

    // Lista de todos os militares disponíveis (candidatos) para seleção
    private List<MilitarCandidatoDTO> candidatos;
}