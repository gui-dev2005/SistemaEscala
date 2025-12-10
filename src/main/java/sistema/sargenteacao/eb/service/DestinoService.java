package sistema.sargenteacao.eb.service;

import sistema.sargenteacao.eb.dto.DestinoDTO;
import sistema.sargenteacao.eb.model.DestinoMilitar;
import sistema.sargenteacao.eb.repository.DestinoRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate; 
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class DestinoService {

    @Autowired
    private DestinoRepository destinoRepository;

    @Autowired
    private CadastroService cadastroService; 

    // Helper: Converte Model para DTO (AGORA RECEBE A DATA DO FILTRO)
    private DestinoDTO toDestinoDTO(DestinoMilitar destino, LocalDate dataFiltro) {
        DestinoDTO dto = new DestinoDTO();
        BeanUtils.copyProperties(destino, dto, "militar");

        if (destino.getMilitar() != null) {
            dto.setMilitarId(destino.getMilitar().getId());
            dto.setNomeMilitar(destino.getMilitar().getPostoGraduacao() + " " + destino.getMilitar().getNomeGuerra());
        }
        
        // **** LÓGICA DINÂMICA ****
        // Calcula o Status e Detalhe corretos com base no dia do filtro
        dto.setStatus(calculateDynamicStatus(destino, dataFiltro));
        dto.setDetalhes(calculateDynamicDetalhe(destino, dataFiltro));
        
        return dto;
    }
    
    /**
     * **NOVO HELPER:** Calcula o STATUS a ser exibido (Entrada/Saída/Ativo).
     */
    private String calculateDynamicStatus(DestinoMilitar destino, LocalDate dataFiltro) {
        String statusOriginal = destino.getStatus();
        LocalDate dataInicioDestino = destino.getDataHoraInicioPrevisto().toLocalDate();
        LocalDate dataFimDestino = destino.getDataHoraFimPrevisto().toLocalDate();

        // Se a data do filtro for a data de FIM (e não for a mesma do início)
        if (dataFiltro.equals(dataFimDestino) && !dataFiltro.equals(dataInicioDestino)) {
            if ("PENDENTE_INICIO".equals(statusOriginal)) {
                // O militar deveria ter iniciado ontem, está saindo hoje, mas nem atestou a entrada.
                return "Pendente (Saída)";
            }
            if ("ATIVO".equals(statusOriginal)) {
                // O militar está em serviço e sai hoje.
                return "Ativo (Saída)";
            }
        }
        
        // Se a data do filtro for a data de INÍCIO
        if (dataFiltro.equals(dataInicioDestino)) {
             if ("PENDENTE_INICIO".equals(statusOriginal)) {
                return "Pendente (Entrada)";
            }
        }
        
        // Para qualquer outro caso (ex: meio de uma missão longa)
        return statusOriginal;
    }

    /**
     * **NOVO HELPER:** Calcula o DETALHE a ser exibido (Entrada/Saída).
     */
    private String calculateDynamicDetalhe(DestinoMilitar destino, LocalDate dataFiltro) {
        String detalheOriginal = destino.getDetalhes();
        LocalDate dataInicioDestino = destino.getDataHoraInicioPrevisto().toLocalDate();
        LocalDate dataFimDestino = destino.getDataHoraFimPrevisto().toLocalDate();

        if (dataFiltro.equals(dataFimDestino) && !dataFiltro.equals(dataInicioDestino)) {
            return detalheOriginal + " (Término)";
        }
        
        if (dataFiltro.equals(dataInicioDestino)) {
             return detalheOriginal + " (Início)";
        }

        // Se estiver no meio de um destino de vários dias
        return detalheOriginal + " (Em curso)";
    }


    /**
     * Lista todos os destinos ATIVOS ou PENDENTES que sobrepõem o período de datas.
     * Se as datas forem nulas, assume o dia de hoje.
     */
    @Transactional(readOnly = true)
    public List<DestinoDTO> findAllAtivosOuPendentes(LocalDate dataInicio, LocalDate dataFim) {
        
        LocalDate hoje = LocalDate.now();
        // Se dataInicio for nula, usa hoje.
        LocalDate inicioFiltro = (dataInicio != null) ? dataInicio : hoje;
        // Se dataFim for nula, usa a dataInicio (ou hoje)
        LocalDate fimFiltro = (dataFim != null) ? dataFim : inicioFiltro;
        
        LocalDateTime rangeStart = inicioFiltro.atStartOfDay(); 
        LocalDateTime rangeEnd = fimFiltro.plusDays(1).atStartOfDay(); 
        
        // Chama o novo método do repositório
        List<DestinoMilitar> destinos = destinoRepository.findAtivosPendentesInDateRange(rangeStart, rangeEnd);
        
        // **** MUDANÇA PRINCIPAL ****
        // Mapeia os resultados e passa a DATA DO FILTRO para o conversor DTO
        // Usamos 'inicioFiltro' como referência de "qual dia" o usuário está vendo.
        // (Isso assume que o filtro de range é usado principalmente para ver dias individuais)
        return destinos.stream()
                .map(destino -> toDestinoDTO(destino, inicioFiltro)) // Passa a data do filtro
                .collect(Collectors.toList());
    }

    /**
     * Atesta o INÍCIO de um destino PENDENTE, registrando a hora real e mudando para ATIVO.
     * (Sem alterações)
     */
    @Transactional
    public DestinoDTO atestarInicio(Long id) {
        DestinoMilitar destino = destinoRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Destino não encontrado."));

        if (!"PENDENTE_INICIO".equals(destino.getStatus())) {
            throw new IllegalStateException("O destino não está pendente de início. Status atual: " + destino.getStatus());
        }

        destino.setDataHoraInicioReal(LocalDateTime.now());
        destino.setStatus("ATIVO");

        // Retorna o DTO atualizado (usando a data de hoje como filtro)
        return toDestinoDTO(destinoRepository.save(destino), LocalDate.now());
    }

    /**
     * Atesta o FIM de um destino ATIVO, registrando a hora real, mudando para FINALIZADO
     * (Sem alterações)
     */
    @Transactional
    public DestinoDTO atestarFim(Long id) {
        DestinoMilitar destino = destinoRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Destino não encontrado."));

        if (!"ATIVO".equals(destino.getStatus())) {
            throw new IllegalStateException("O destino não está ativo. Status atual: " + destino.getStatus());
        }
        
        destino.setDataHoraFimReal(LocalDateTime.now());
        destino.setStatus("FINALIZADO");
        
        DestinoMilitar savedDestino = destinoRepository.save(destino);
        
        // cadastroService.atualizarControleDeServico( ... )
        
        // Retorna o DTO atualizado (usando a data de hoje como filtro)
        return toDestinoDTO(savedDestino, LocalDate.now());
    }
}