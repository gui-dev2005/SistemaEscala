package sistema.sargenteacao.eb.dto;

import java.time.LocalDate;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AusenciaDTO {

    private Long id;
    
    @NotNull(message = "O militar é obrigatório.")
    private Long militarId; // Usado para o formulário de seleção
    private String nomeMilitar; // Usado para exibição na tabela

    @NotNull(message = "A data de início é obrigatória.")
    private LocalDate dataInicio;

    @NotNull(message = "A data de fim é obrigatória.")
    private LocalDate dataFim;

    @NotBlank(message = "O motivo é obrigatório.")
    private String motivo;
    
    private String status; // Exibição na tabela (Ativa, Futura, Finalizada)

    // Campo de feedback para o usuário sobre a substituição
    private String feedbackSubstituicao;
}