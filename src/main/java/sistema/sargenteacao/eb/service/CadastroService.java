package sistema.sargenteacao.eb.service;

import sistema.sargenteacao.eb.model.Militar;
import sistema.sargenteacao.eb.model.Missao;
import sistema.sargenteacao.eb.model.Apoio;
import sistema.sargenteacao.eb.model.Escala;
import sistema.sargenteacao.eb.model.Ausencia;
import sistema.sargenteacao.eb.model.ApoioHistorico;
import sistema.sargenteacao.eb.repository.MilitarRepository;
import sistema.sargenteacao.eb.repository.MissaoRepository;
import sistema.sargenteacao.eb.repository.ApoioRepository;
import sistema.sargenteacao.eb.repository.EscalaRepository;
import sistema.sargenteacao.eb.repository.AusenciaRepository;
import sistema.sargenteacao.eb.repository.ApoioHistoricoRepository;
import sistema.sargenteacao.eb.dto.MilitarDTO;

import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class CadastroService {

    @Autowired private MilitarRepository militarRepository;
    @Autowired private MissaoRepository missaoRepository;
    @Autowired private ApoioRepository apoioRepository;
    @Autowired private EscalaRepository escalaRepository;
    @Autowired private AusenciaRepository ausenciaRepository;
    @Autowired private ApoioHistoricoRepository apoioHistoricoRepository;

    @Transactional(readOnly = true)
    public List<MilitarDTO> findAllMilitares() {
        List<Militar> militares = militarRepository.findAllBySituacao("ATIVO");
        return militares.stream()
                .map(this::convertToDto)
                .sorted(Comparator.comparing(MilitarDTO::getNomeGuerra, String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
    }

    @Transactional 
    public MilitarDTO saveMilitar(MilitarDTO militarDTO) {
         Militar militar; 
         if (militarDTO.getId() != null) { 
             militar = militarRepository.findById(militarDTO.getId())
                     .orElseThrow(() -> new IllegalArgumentException("Militar não encontrado.")); 
         } else { 
             if (militarRepository.existsByMatricula(militarDTO.getMatricula())) { 
                 throw new IllegalArgumentException("Matrícula '" + militarDTO.getMatricula() + "' já cadastrada."); 
             } 
             militar = new Militar(); 
         } 
         
         BeanUtils.copyProperties(militarDTO, militar); 
         
         // **** LÓGICA AUTOMÁTICA PARA TIPO MILITAR ****
         // O banco exige este campo. Se o posto for "Sd EV", salva como EV. Senão, EP.
         if (militar.getPostoGraduacao() != null && militar.getPostoGraduacao().contains("EV")) {
             militar.setTipoMilitar("EV");
         } else {
             militar.setTipoMilitar("EP"); // Todo o resto (Sgt, Ten, Cb, Sd EP) vira EP
         }

         if (militar.getMissoes() == null) militar.setMissoes(new ArrayList<>()); 
         if (militar.getApoios() == null) militar.setApoios(new ArrayList<>()); 
         
         Militar savedMilitar = militarRepository.save(militar); 
         return convertToDto(savedMilitar);
     }

    @Transactional(readOnly = true) 
    public MilitarDTO findMilitarById(Long id) {
         Militar militar = militarRepository.findById(id)
                 .orElseThrow(() -> new IllegalArgumentException("Militar não encontrado.")); 
         return convertToDto(militar);
    }

    @Transactional(readOnly = true) 
    public List<MilitarDTO> findMilitaresFiltradosOrdenados(String tipo, Integer ano, String ordem) {
         List<Militar> militares; 
         
         if (ano != null) { 
             LocalDate inicioAno = LocalDate.of(ano, 1, 1); 
             LocalDate fimAno = LocalDate.of(ano, 12, 31); 
             militares = militarRepository.findByDataIncorporacaoBetween(inicioAno, fimAno); 
         } else { 
             militares = militarRepository.findAllBySituacao("ATIVO"); 
         } 

         Comparator<Militar> comparator = Comparator.comparing(Militar::getNomeGuerra, String.CASE_INSENSITIVE_ORDER); 
         
         if ("ANTIGO_MODERNO".equals(ordem)) { 
             comparator = Comparator.comparing(Militar::getDataIncorporacao, Comparator.nullsLast(Comparator.naturalOrder())); 
         } else if ("MODERNO_ANTIGO".equals(ordem)) { 
             comparator = Comparator.comparing(Militar::getDataIncorporacao, Comparator.nullsLast(Comparator.reverseOrder())); 
         } else if ("NASC_MAIS_VELHO".equals(ordem)) { 
             comparator = Comparator.comparing(Militar::getDataNascimento, Comparator.nullsLast(Comparator.naturalOrder())); 
         } else if ("NASC_MAIS_NOVO".equals(ordem)) { 
             comparator = Comparator.comparing(Militar::getDataNascimento, Comparator.nullsLast(Comparator.reverseOrder())); 
         } 
         
         militares.sort(comparator); 
         return militares.stream().map(this::convertToDto).collect(Collectors.toList());
     }

    @Transactional
    public void deleteMilitar(Long id) {
        Militar militar = militarRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Militar não encontrado com ID: " + id));

        List<Escala> escalasFuturas = escalaRepository.findFutureByMilitarId(id, LocalDate.now());
        if (!escalasFuturas.isEmpty()) {
            String datasFuturas = escalasFuturas.stream()
                    .map(e -> e.getDataServico().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")))
                    .collect(Collectors.joining(", "));
            throw new DataIntegrityViolationException("Exclusão cancelada: militar possui escalas futuras em: " + datasFuturas);
        }

        List<Escala> escalasDoMilitar = escalaRepository.findByMilitarId(id);
        if (!escalasDoMilitar.isEmpty()) {
            escalasDoMilitar.forEach(e -> { e.setMilitar(null); e.setObservacao("(Militar Excluído)"); });
            escalaRepository.saveAll(escalasDoMilitar);
        }

        List<Missao> missoesAfetadas = missaoRepository.findByMilitaresEscaladosContains(militar);
        if (missoesAfetadas != null && !missoesAfetadas.isEmpty()) {
            missoesAfetadas.forEach(missao -> {
                if(missao.getMilitaresEscalados() != null) missao.getMilitaresEscalados().remove(militar);
            });
        }

        List<Apoio> apoiosAfetados = apoioRepository.findByMilitaresEscaladosContains(militar);
        if (apoiosAfetados != null && !apoiosAfetados.isEmpty()) {
             apoiosAfetados.forEach(apoio -> {
                 if(apoio.getMilitaresEscalados() != null) apoio.getMilitaresEscalados().remove(militar);
             });
        }

        List<Ausencia> ausenciasDoMilitar = ausenciaRepository.findByMilitarId(id);
        if (!ausenciasDoMilitar.isEmpty()) {
            ausenciaRepository.deleteAll(ausenciasDoMilitar);
        }

        List<ApoioHistorico> historicosApoio = apoioHistoricoRepository.findByMilitarId(id);
        if (historicosApoio != null && !historicosApoio.isEmpty()) {
            apoioHistoricoRepository.deleteAll(historicosApoio);
        }

        militarRepository.delete(militar);
    }

    private MilitarDTO convertToDto(Militar militar) {
        MilitarDTO dto = new MilitarDTO(); 
        BeanUtils.copyProperties(militar, dto);
        if (dto.getSaldoFolgas() == null) dto.setSaldoFolgas(0.0);
        return dto;
    }
    
    @Transactional(readOnly = true) 
    public List<Militar> findByDataIncorporacaoBetween(LocalDate inicioAno, LocalDate fimAno) { 
        return militarRepository.findByDataIncorporacaoBetween(inicioAno, fimAno); 
    }
    
    public void atualizarControleDeServico(Long id, java.time.LocalDateTime now, String destino) {
        System.out.println("Placeholder: atualizarControleDeServico chamado para militar ID: " + id);
    }
}