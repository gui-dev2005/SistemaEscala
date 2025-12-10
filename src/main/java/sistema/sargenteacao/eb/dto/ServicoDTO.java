package sistema.sargenteacao.eb.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ServicoDTO {
    private Long id;
    private String nome; // Ex: "PCP", "Guarda"
    private Integer quantidadeRequerida; // Ex: 2
}