package sistema.sargenteacao.eb.service;

import sistema.sargenteacao.eb.model.Militar;
import sistema.sargenteacao.eb.model.TipoServico;
import sistema.sargenteacao.eb.model.RestricaoServico;
import sistema.sargenteacao.eb.repository.MilitarRepository;
import sistema.sargenteacao.eb.repository.RestricaoServicoRepository;
import sistema.sargenteacao.eb.dto.RestricaoServicoDTO;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class RestricaoService {

    @Autowired
    private RestricaoServicoRepository restricaoRepository;

    @Autowired
    private MilitarRepository militarRepository;
    
    @Autowired
    private TipoServicoService tipoServicoService; 

    // Helper: Converte Model para DTO (Sem alterações)
    private RestricaoServicoDTO toRestricaoDTO(RestricaoServico restricao) {
        RestricaoServicoDTO dto = new RestricaoServicoDTO();
        BeanUtils.copyProperties(restricao, dto, "militar", "tipoServico"); 
        if (restricao.getMilitar() != null) {
            dto.setMilitarId(restricao.getMilitar().getId());
            dto.setNomeMilitar(restricao.getMilitar().getPostoGraduacao() + " " + restricao.getMilitar().getNomeGuerra());
        }
        if (restricao.getTipoServico() != null) {
            dto.setTipoServicoId(restricao.getTipoServico().getId());
            dto.setNomeServico(restricao.getTipoServico().getNome());
        }
        return dto;
    }

    // 1. Busca todas as restrições (Sem alterações)
    @Transactional(readOnly = true)
    public List<RestricaoServicoDTO> findAllRestricoes() {
        return restricaoRepository.findAll().stream()
            .map(this::toRestricaoDTO)
            .collect(Collectors.toList());
    }
    
    // 2. Salva ou atualiza uma restrição (MÉTODO ATUALIZADO)
    @Transactional
    public RestricaoServicoDTO saveRestricao(RestricaoServicoDTO dto) {

        RestricaoServico restricao = (dto.getId() != null) 
             ? restricaoRepository.findById(dto.getId()).orElseGet(RestricaoServico::new)
             : new RestricaoServico();

        // Copia campos simples
        BeanUtils.copyProperties(dto, restricao, "id", "militarId", "tipoServicoId", "tipoServico");

        // Anexa o Militar
        Militar militar = militarRepository.findById(dto.getMilitarId())
            .orElseThrow(() -> new IllegalArgumentException("Militar não encontrado."));
        restricao.setMilitar(militar);
        
        // **** LÓGICA ATUALIZADA ****
        // Se for uma regra Global, o serviço fica nulo
        if ("SOMENTE_VERMELHA".equals(dto.getTipoRestricao())) {
            restricao.setTipoServico(null);
            
            // Valida duplicidade de regra global
             if (dto.getId() == null && restricaoRepository.existsByMilitarIdAndTipoRestricao(dto.getMilitarId(), dto.getTipoRestricao())) {
                throw new IllegalArgumentException("Este militar já possui esta regra global ('Somente Vermelha').");
            }

        } 
        // Se for uma regra Específica (PROIBIDO, UNICO_PERMITIDO), o serviço é obrigatório
        else {
            if (dto.getTipoServicoId() == null) {
                throw new IllegalArgumentException("O 'Serviço' é obrigatório para este tipo de regra.");
            }
            // Validação de duplicidade (apenas para novas restrições)
            if (dto.getId() == null && restricaoRepository.existsByMilitarIdAndTipoServicoId(dto.getMilitarId(), dto.getTipoServicoId())) {
                 throw new IllegalArgumentException("Este militar já possui uma restrição cadastrada para este serviço.");
            }
            
            // Anexa o Serviço (Entity)
            TipoServico tipoServico = tipoServicoService.findById(dto.getTipoServicoId());
            restricao.setTipoServico(tipoServico);
        }

        RestricaoServico savedRestricao = restricaoRepository.save(restricao);
        
        return toRestricaoDTO(savedRestricao);
    }
    
    // 3. Busca por ID (Sem alterações)
    @Transactional(readOnly = true)
    public RestricaoServicoDTO findById(Long id) {
        RestricaoServico restricao = restricaoRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Restrição não encontrada com ID: " + id));
        return toRestricaoDTO(restricao);
    }

    // 4. Deleta uma restrição (Sem alterações)
    @Transactional
    public void deleteRestricao(Long id) {
        restricaoRepository.deleteById(id);
    }
    
    // ... outros métodos ...
}