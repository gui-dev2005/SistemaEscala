package sistema.sargenteacao.eb.service;

import sistema.sargenteacao.eb.model.Ausencia;
import sistema.sargenteacao.eb.model.Militar;
import sistema.sargenteacao.eb.model.DestinoMilitar; // NOVO IMPORT
import sistema.sargenteacao.eb.repository.AusenciaRepository;
import sistema.sargenteacao.eb.repository.MilitarRepository;
import sistema.sargenteacao.eb.repository.DestinoRepository; // NOVO IMPORT
import sistema.sargenteacao.eb.dto.AusenciaDTO;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class AusenciaService {

    @Autowired private AusenciaRepository ausenciaRepository;
    @Autowired private MilitarRepository militarRepository;
    @Autowired @Lazy private EscalaService escalaService; 

    // **** NOVO REPOSITÓRIO INJETADO ****
    @Autowired 
    private DestinoRepository destinoRepository;

    private AusenciaDTO toAusenciaDTO(Ausencia ausencia) {
        // ... (lógica interna do DTO sem alterações) ...
        AusenciaDTO dto = new AusenciaDTO();
        BeanUtils.copyProperties(ausencia, dto, "militar");
        if(ausencia.getMilitar() != null){
            dto.setMilitarId(ausencia.getMilitar().getId());
            dto.setNomeMilitar(ausencia.getMilitar().getPostoGraduacao() + " " + ausencia.getMilitar().getNomeGuerra());
        }
        LocalDate hoje = LocalDate.now();
        if (ausencia.getDataInicio().isAfter(hoje)) dto.setStatus("Futura");
        else if (hoje.isAfter(ausencia.getDataFim())) dto.setStatus("Finalizada");
        else dto.setStatus("Ativa");
        return dto;
    }

    @Transactional(readOnly = true)
    public List<AusenciaDTO> findAllAusencias() {
         LocalDate hoje = LocalDate.now();
         return ausenciaRepository.findByDataFimAfterOrderByDataInicioAsc(hoje.minusDays(1))
                .stream()
                .map(this::toAusenciaDTO)
                .collect(Collectors.toList());
    }

    @Transactional
    public AusenciaDTO saveAusencia(AusenciaDTO ausenciaDTO) {
        Ausencia ausencia = new Ausencia();
        BeanUtils.copyProperties(ausenciaDTO, ausencia, "id", "militarId", "nomeMilitar", "status", "feedbackSubstituicao");
        Militar militar = militarRepository.findById(ausenciaDTO.getMilitarId()).orElseThrow(() -> new IllegalArgumentException("Militar não encontrado."));
        ausencia.setMilitar(militar);
        if (ausenciaDTO.getId() != null) ausencia.setId(ausenciaDTO.getId());
        if (ausenciaDTO.getDataFim().isBefore(ausenciaDTO.getDataInicio())) throw new IllegalArgumentException("A data de fim não pode ser anterior à data de início.");

        // 1. Salva a ausência
        Ausencia savedAusencia = ausenciaRepository.save(ausencia);

        // **** NOVO: Sincroniza com DestinoMilitar ****
        sincronizarDestinoDaAusencia(savedAusencia);
        
        // 2. Chama o EscalaService para atualizar a escala (lógica existente)
        String feedback = "-";
        if (escalaService != null) {
            try {
                feedback = escalaService.handleAusenciaCriada(savedAusencia.getMilitar().getId(), savedAusencia.getDataInicio(), savedAusencia.getDataFim());
            } catch (Exception e) {
                 System.err.println("Erro durante a substituição automática da escala: " + e.getMessage()); e.printStackTrace();
                 feedback = "Ausência registrada, mas houve erro na substituição: " + e.getMessage();
            }
        }
        AusenciaDTO resultDTO = toAusenciaDTO(savedAusencia);
        resultDTO.setFeedbackSubstituicao(feedback);
        return resultDTO;
    }

    /**
     * **NOVO MÉTODO HELPER**
     * Cria ou atualiza um registro em DestinoMilitar com base na Ausencia.
     */
    private void sincronizarDestinoDaAusencia(Ausencia ausencia) {
        // Tenta encontrar um destino existente vinculado a esta ausência
        DestinoMilitar destino = destinoRepository
            .findByIdOrigemAndTipoDestino(ausencia.getId(), "Ausência") //
            .orElse(new DestinoMilitar()); // Se não encontrar, cria um novo

        destino.setMilitar(ausencia.getMilitar());
        destino.setTipoDestino("Ausência"); // Tipo Fixo
        destino.setDetalhes(ausencia.getMotivo()); // Ex: "Férias", "Dispensa Médica"
        
        // Converte LocalDate para LocalDateTime (início do dia)
        destino.setDataHoraInicioPrevisto(ausencia.getDataInicio().atStartOfDay());
        // Fim é 00:00 do dia *seguinte* ao último dia (para cobrir o dia 24 inteiro)
        destino.setDataHoraFimPrevisto(ausencia.getDataFim().plusDays(1).atStartOfDay()); 
        
        // Uma ausência, por padrão, já está "ATIVA" (diferente de um serviço que fica PENDENTE)
        destino.setStatus("ATIVO"); 
        destino.setIdOrigem(ausencia.getId()); // Vincula o ID da Ausencia

        destinoRepository.save(destino);
    }


    @Transactional
    public void deleteAusencia(Long id) {
        Ausencia ausencia = ausenciaRepository.findById(id).orElse(null);
        if (ausencia != null) {
            // 1. Tenta reverter a escala (lógica existente)
            if (escalaService != null) {
                try {
                    escalaService.handleAusenciaRemovida(ausencia.getMilitar().getId(), ausencia.getDataInicio(), ausencia.getDataFim());
                } catch (Exception e) { System.err.println("Erro ao tentar reverter escala: " + e.getMessage()); e.printStackTrace(); }
            }
            
            // **** NOVO: Deleta o DestinoMilitar vinculado ****
            destinoRepository.deleteByIdOrigemAndTipoDestino(id, "Ausência"); //

            // 2. Deleta a ausência
            ausenciaRepository.deleteById(id);
        } else {
            System.err.println("Ausência ID " + id + " não encontrada para exclusão.");
        }
    }

    // Método usado pelo EscalaService (sem alterações)
    @Transactional(readOnly = true)
    public List<Ausencia> findByMotivoAndDataFimBetween(String motivo, LocalDate inicio, LocalDate fim) {
        return ausenciaRepository.findByMotivoAndDataFimBetween(motivo, inicio, fim);
    }
}