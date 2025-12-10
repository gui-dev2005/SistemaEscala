package sistema.sargenteacao.eb.dto;

import lombok.Data;
import java.util.List;
import java.util.ArrayList;

@Data
public class TipoServicoDTO {
    private Long id;
    private String nome;
    private Integer quantidadeDiariaRequerida;
    private boolean permiteTroca;
    private boolean permiteCompra;
    private String regraEscalacao;
    
    // Recebe os IDs dos checkboxes marcados no formulário
    private List<Long> militaresElegiveisIds = new ArrayList<>();
}