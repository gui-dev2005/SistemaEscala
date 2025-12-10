package sistema.sargenteacao.eb.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class RestricaoServicoDTO {

    private Long id;
    
    @NotNull(message = "O militar é obrigatório.")
    private Long militarId;
    private String nomeMilitar; // Para exibição na tabela

    // ** ATUALIZADO: Não é mais @NotNull **
    private Long tipoServicoId;
    private String nomeServico; // Para exibição na tabela

    @NotBlank(message = "O tipo de restrição é obrigatório.")
    private String tipoRestricao; // PROIBIDO, UNICO_PERMITIDO, SOMENTE_VERMELHA

    @NotBlank(message = "O motivo é obrigatório.")
    private String motivo;
}