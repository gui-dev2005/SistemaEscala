package sistema.sargenteacao.eb.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sistema.sargenteacao.eb.dto.ServicoDTO;
import sistema.sargenteacao.eb.model.Servico;
import sistema.sargenteacao.eb.repository.ServicoRepository;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ServicoService {

    @Autowired
    private ServicoRepository servicoRepository;

    private ServicoDTO toDTO(Servico servico) {
        ServicoDTO dto = new ServicoDTO();
        BeanUtils.copyProperties(servico, dto);
        return dto;
    }

    private Servico toEntity(ServicoDTO dto) {
        // Busca a entidade se for edição, senão cria uma nova.
        Servico servico = (dto.getId() != null) 
            ? servicoRepository.findById(dto.getId()).orElse(new Servico()) 
            : new Servico();
        BeanUtils.copyProperties(dto, servico);
        return servico;
    }

    // 1. Busca todos (para listagem na Aba 2)
    @Transactional(readOnly = true)
    public List<ServicoDTO> findAllServicos() {
        return servicoRepository.findAll().stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    // 2. Salva ou atualiza um Serviço Rotineiro/Missão (CRUD)
    @Transactional
    public ServicoDTO saveServico(ServicoDTO dto) {
        Servico servico = toEntity(dto);
        Servico saved = servicoRepository.save(servico);
        return toDTO(saved);
    }
    
    // 3. Busca por ID (para edição)
    @Transactional(readOnly = true)
    public ServicoDTO findById(Long id) {
        Servico servico = servicoRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Serviço Rotineiro não encontrado com ID: " + id));
        return toDTO(servico);
    }

    // 4. Deleta um serviço
    @Transactional
    public void deleteServico(Long id) {
        if (!servicoRepository.existsById(id)) {
            throw new IllegalArgumentException("Serviço Rotineiro não encontrado para exclusão.");
        }
        servicoRepository.deleteById(id);
    }
}