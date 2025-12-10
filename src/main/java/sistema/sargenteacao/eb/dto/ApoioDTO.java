package sistema.sargenteacao.eb.dto;

import lombok.Data; // Se usar Lombok
import java.time.LocalDate;

@Data
public class ApoioDTO {
    private Long id;
    private String nome;
    private LocalDate dataInicio;
    private LocalDate dataFim;
    private String status;
    
    // Campos antigos (mantém para compatibilidade ou remove se não usar mais)
    private Integer quantidadeRequerida; // Será a soma dos abaixo
    
    // --- NOVOS CAMPOS ---
    private Integer qtdSargentos = 0;
    private Integer qtdCabos = 0;
    private Integer qtdSoldados = 0; // Engloba EV e EP
    // --------------------

    private String militaresEscaladosNomes;
    private java.util.List<Long> militaresSelecionadosIds;
    private String modoGeracao; // "AUTOMATICO" ou "MANUAL"
}