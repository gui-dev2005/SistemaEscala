package sistema.sargenteacao.eb.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.List;

@Data
public class MissaoDTO {

    private Long id;

    @NotBlank(message = "O nome da missão é obrigatório.")
    private String nome;

    @NotBlank(message = "O tipo da missão é obrigatório.")
    private String tipo;

    // Removemos @NotNull aqui, pois calcularemos automaticamente pelo tamanho da lista
    private Integer quantidadeRequerida;

    @NotNull(message = "A data de início é obrigatória.")
    @DateTimeFormat(pattern = "yyyy-MM-dd") // Apenas data
    private LocalDate dataInicio;

    @NotNull(message = "A data de fim é obrigatória.")
    @DateTimeFormat(pattern = "yyyy-MM-dd") // Apenas data
    private LocalDate dataFim;

    private boolean concedeDispensa;
    private Integer diasDispensa;

    @NotNull(message = "É obrigatório selecionar os militares.")
    @Size(min = 1, message = "Selecione pelo menos um militar.")
    private List<Long> militaresEscaladosIds;

    // Campos de exibição
    private String periodo;
    private String status;
    private String militaresEscaladosNomes;
}