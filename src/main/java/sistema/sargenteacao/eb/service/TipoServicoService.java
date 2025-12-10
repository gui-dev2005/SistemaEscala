package sistema.sargenteacao.eb.service;

import sistema.sargenteacao.eb.model.TipoServico;
import sistema.sargenteacao.eb.repository.TipoServicoRepository;
import sistema.sargenteacao.eb.dto.TipoServicoDTO;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class TipoServicoService {

    @Autowired
    private TipoServicoRepository tipoServicoRepository;

    private TipoServicoDTO toTipoServicoDTO(TipoServico tipoServico) {
        TipoServicoDTO dto = new TipoServicoDTO();
        BeanUtils.copyProperties(tipoServico, dto);
        return dto;
    }

    /**
     * Retorna todos os Tipos de Serviço como DTOs, usado pelo Controller para preencher o dropdown.
     */
    @Transactional(readOnly = true)
    public List<TipoServicoDTO> findAllServicos() {
        return tipoServicoRepository.findAll().stream()
                .map(this::toTipoServicoDTO)
                .collect(Collectors.toList());
    }
    
    /**
     * Retorna a Entity TipoServico pelo ID, usado por outras Services como RestricaoService.
     */
    @Transactional(readOnly = true)
    public TipoServico findById(Long id) {
        return tipoServicoRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Tipo de Serviço não encontrado: ID " + id));
    }
    
    // Adicionar aqui a lógica de CRUD para a tela de Configurações, se necessário.
}