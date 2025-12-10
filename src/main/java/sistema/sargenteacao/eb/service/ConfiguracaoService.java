package sistema.sargenteacao.eb.service;

import sistema.sargenteacao.eb.dto.TipoServicoDTO;
import sistema.sargenteacao.eb.model.Militar;
import sistema.sargenteacao.eb.model.TipoServico;
import sistema.sargenteacao.eb.repository.MilitarRepository;
import sistema.sargenteacao.eb.repository.TipoServicoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;
import java.util.Map;

@Service
public class ConfiguracaoService {

    @Autowired private TipoServicoRepository tipoServicoRepository;
    @Autowired private MilitarRepository militarRepository;

    public List<TipoServico> findAllTiposServico() {
        return tipoServicoRepository.findAll();
    }

    @Transactional
    public void saveTipoServico(TipoServicoDTO dto) {
        TipoServico tipoServico;
        if (dto.getId() != null) {
            tipoServico = tipoServicoRepository.findById(dto.getId()).orElse(new TipoServico());
        } else {
            tipoServico = new TipoServico();
        }
        
        tipoServico.setNome(dto.getNome());
        tipoServico.setQuantidadeDiariaRequerida(dto.getQuantidadeDiariaRequerida());
        tipoServico.setPermiteTroca(dto.isPermiteTroca());
        tipoServico.setPermiteCompra(dto.isPermiteCompra());
        
        // Salva a regra de escalação (se vier nula, define padrão)
        if (dto.getRegraEscalacao() != null) {
             tipoServico.setRegraEscalacao(dto.getRegraEscalacao());
        } else if (tipoServico.getRegraEscalacao() == null) {
             tipoServico.setRegraEscalacao("ANTIGO_PREFERENCIALMENTE");
        }

        // **** LOGICA DA LISTA DE ELEGIVEIS ****
        if (dto.getMilitaresElegiveisIds() != null && !dto.getMilitaresElegiveisIds().isEmpty()) {
            List<Militar> militares = militarRepository.findAllById(dto.getMilitaresElegiveisIds());
            tipoServico.setMilitaresElegiveis(militares);
        } else {
            // Se não selecionou ninguém, limpa a lista (ou lança erro se for obrigatório)
            tipoServico.getMilitaresElegiveis().clear();
        }

        tipoServicoRepository.save(tipoServico);
    }

    public void deleteTipoServico(Long id) {
        tipoServicoRepository.deleteById(id);
    }
    
    @Transactional
    public void atualizarHierarquia(Map<String, String> params) {
        // Itera sobre os parâmetros (ex: regra-1=MODERNO, regra-2=ANTIGO)
        for (Map.Entry<String, String> entry : params.entrySet()) {
            if (entry.getKey().startsWith("regra-")) {
                try {
                    Long id = Long.parseLong(entry.getKey().replace("regra-", ""));
                    String novaRegra = entry.getValue();
                    tipoServicoRepository.findById(id).ifPresent(servico -> {
                        servico.setRegraEscalacao(novaRegra);
                        tipoServicoRepository.save(servico);
                    });
                } catch (NumberFormatException e) {
                    // ignora chaves inválidas
                }
            }
        }
    }
    
    @Transactional(readOnly = true)
    public TipoServicoDTO findDtoById(Long id) {
        TipoServico servico = tipoServicoRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Serviço não encontrado"));
            
        TipoServicoDTO dto = new TipoServicoDTO();
        dto.setId(servico.getId());
        dto.setNome(servico.getNome());
        dto.setQuantidadeDiariaRequerida(servico.getQuantidadeDiariaRequerida());
        dto.setPermiteTroca(servico.isPermiteTroca());
        dto.setPermiteCompra(servico.isPermiteCompra());
        dto.setRegraEscalacao(servico.getRegraEscalacao());
        
        // Preenche os IDs selecionados
        if (servico.getMilitaresElegiveis() != null) {
            dto.setMilitaresElegiveisIds(
                servico.getMilitaresElegiveis().stream()
                       .map(Militar::getId)
                       .collect(Collectors.toList())
            );
        }
        
        return dto;
    }
}