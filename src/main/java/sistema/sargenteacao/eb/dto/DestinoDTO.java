package sistema.sargenteacao.eb.dto;

import lombok.Data;
import java.time.LocalDate; // NOVO IMPORT
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Data
public class DestinoDTO {

    private Long id;
    
    private Long militarId; 
    private String nomeMilitar; // Ex: Cb João
    
    private String tipoDestino; // Ex: Serviço, Folga, Missão
    private String detalhes;    // Ex: Plantão G4 (Início)

    private LocalDateTime dataHoraInicioPrevisto;
    private LocalDateTime dataHoraFimPrevisto;
    private LocalDateTime dataHoraInicioReal; 
    private LocalDateTime dataHoraFimReal;    
    
    private String status; // Ex: PENDENTE_INICIO, Ativo (Saída), Pendente (Entrada)
    
    // Este campo é usado internamente pelo DestinoService para calcular o status
    private transient LocalDate dataFiltro; 
    
    // Método utilitário para formatar a hora/data (Sem alterações)
    public String getDataHoraFormatada(LocalDateTime dateTime) {
        if (dateTime == null) return "N/A";
        return dateTime.format(DateTimeFormatter.ofPattern("dd/MM HH:mm"));
    }
    
    // Retorna a hora real de início (ou N/A) (Sem alterações)
    public String getHoraInicioRealFormatada() {
        if (dataHoraInicioReal == null) return "Pendente";
        return dataHoraInicioReal.format(DateTimeFormatter.ofPattern("HH:mm"));
    }

    // Retorna a hora real de fim (ou N/A) (Sem alterações)
    public String getHoraFimRealFormatada() {
        if (dataHoraFimReal == null) return "Previsto";
        return dataHoraFimReal.format(DateTimeFormatter.ofPattern("HH:mm"));
    }
    
    /**
     * Método para determinar a classe do badge de status
     * **ATUALIZADO** para incluir os status dinâmicos.
     */
    public String getStatusBadgeClass() {
        if (status == null) return "bg-red-100 text-red-800";
        
        // Verifica o início da string de status
        if (status.startsWith("ATIVO")) { // Captura "ATIVO" e "Ativo (Saída)"
            return "bg-green-100 text-green-800";
        }
        if (status.startsWith("Pendente")) { // Captura "Pendente (Entrada)" e "Pendente (Saída)"
            return "bg-yellow-100 text-yellow-800";
        }
        
        // Fallback para os status originais
        return switch (status) {
            case "PENDENTE_INICIO" -> "bg-yellow-100 text-yellow-800";
            case "FINALIZADO" -> "bg-gray-100 text-gray-600";
            default -> "bg-red-100 text-red-800";
        };
    }
}