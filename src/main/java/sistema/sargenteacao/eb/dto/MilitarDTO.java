package sistema.sargenteacao.eb.dto;

import java.time.LocalDate;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class MilitarDTO {

    private Long id; 

    @NotBlank(message = "O Posto/Graduação é obrigatório.")
    private String postoGraduacao;

    @NotBlank(message = "O Nome de Guerra é obrigatório.")
    private String nomeGuerra;
    
    // REMOVIDO: private String tipoMilitar;
    
    @NotBlank(message = "O Nome Completo é obrigatório.")
    private String nomeCompleto;

    @NotBlank(message = "A Matrícula é obrigatória.")
    @Size(max = 20, message = "A matrícula não pode ter mais de 20 caracteres.")
    private String matricula;

    @NotBlank(message = "A Situação é obrigatória.")
    private String situacao;

    @NotNull(message = "A Data de Nascimento é obrigatória.")
    private LocalDate dataNascimento;
    
    private LocalDate dataIncorporacao;
    private LocalDate dataPromocao;
    
    // REMOVIDOS: endereco, nomePai, nomeMae, email, telefone
    
    private String secao;

    private LocalDate dataUltimoServico;
    private Double saldoFolgas;
}