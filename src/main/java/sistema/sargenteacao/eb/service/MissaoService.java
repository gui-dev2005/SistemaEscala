package sistema.sargenteacao.eb.service;

import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sistema.sargenteacao.eb.dto.MilitarRankingDTO;
import sistema.sargenteacao.eb.dto.MissaoDTO;
import sistema.sargenteacao.eb.model.*;
import sistema.sargenteacao.eb.repository.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class MissaoService {

    @Autowired private MissaoRepository missaoRepository;
    @Autowired private MilitarRepository militarRepository;
    @Autowired private EscalaRepository escalaRepository;     
    @Autowired private ApoioRepository apoioRepository;       
    @Autowired private AusenciaRepository ausenciaRepository; 
    @Autowired private MissaoHistoricoRepository missaoHistoricoRepository;
    @Autowired private DestinoRepository destinoRepository;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Transactional(readOnly = true)
    public Map<String, List<MilitarRankingDTO>> getRankingDisponiveis(LocalDate dataInicio, LocalDate dataFim) {
        
        List<Militar> todos = militarRepository.findAll().stream()
                .filter(m -> m.getSituacao() != null && m.getSituacao().equalsIgnoreCase("ATIVO"))
                .collect(Collectors.toList());

        List<Missao> todasMissoes = missaoRepository.findAll();
        Map<Long, String> mapaBloqueios = new HashMap<>();
        
        // --- 1. BLOQUEIOS DE QUEM SAI DE SERVIÇO (Dia anterior ao início) ---
        LocalDate diaAnterior = dataInicio.minusDays(1);
        escalaRepository.findMilitaresEmServicoNaData(diaAnterior).forEach(id -> 
            mapaBloqueios.put(id, "Saindo de Sv (" + diaAnterior.format(DateTimeFormatter.ofPattern("dd/MM")) + ")")
        );
        apoioRepository.findMilitaresEmApoioNaData(diaAnterior).forEach(id -> 
            mapaBloqueios.put(id, "Saindo de Apoio")
        );

        // --- 2. BLOQUEIOS DURANTE O PERÍODO (APOIO E ESCALA TÊM PRECEDÊNCIA) ---
        // Se já está escalado ou em apoio, não pode ir para missão.
        for (LocalDate data = dataInicio; !data.isAfter(dataFim); data = data.plusDays(1)) {
            final LocalDate dataLoop = data;
            String dataFmt = data.format(DateTimeFormatter.ofPattern("dd/MM"));

            escalaRepository.findMilitaresEmServicoNaData(data).forEach(id -> mapaBloqueios.put(id, "Escalado Sv " + dataFmt));
            apoioRepository.findMilitaresEmApoioNaData(data).forEach(id -> mapaBloqueios.put(id, "Em Apoio " + dataFmt));
            ausenciaRepository.findMilitaresAusentesNaData(data).forEach(id -> mapaBloqueios.put(id, "Ausente/Férias"));

            // Já está em outra missão?
            todasMissoes.stream()
                .filter(m -> !dataLoop.isBefore(m.getDataInicio()) && !dataLoop.isAfter(m.getDataFim()))
                .flatMap(m -> m.getMilitaresEscalados().stream())
                .map(Militar::getId)
                .forEach(id -> mapaBloqueios.put(id, "Em outra Missão"));
        }

        // --- 3. MONTAGEM DO DTO ---
        List<MissaoHistorico> historicos = missaoHistoricoRepository.findAll();
        Map<Long, LocalDate> ultimasDatas = new HashMap<>();
        for (MissaoHistorico h : historicos) {
            LocalDate atual = ultimasDatas.getOrDefault(h.getMilitar().getId(), LocalDate.MIN);
            if (h.getUltimaData().isAfter(atual)) ultimasDatas.put(h.getMilitar().getId(), h.getUltimaData());
        }

        List<MilitarRankingDTO> dtos = todos.stream().map(m -> {
            LocalDate ultima = ultimasDatas.get(m.getId());
            long diasFolga = (ultima == null) ? 9999 : ChronoUnit.DAYS.between(ultima, LocalDate.now());
            boolean isBloqueado = mapaBloqueios.containsKey(m.getId());
            String motivo = mapaBloqueios.getOrDefault(m.getId(), "");

            return new MilitarRankingDTO(
                m.getId(), m.getNomeGuerra(), m.getPostoGraduacao(),
                ultima, diasFolga, (ultima == null), isBloqueado, motivo
            );
        }).collect(Collectors.toList());

        dtos.sort(Comparator.comparing(MilitarRankingDTO::isBloqueado)
                .thenComparing(MilitarRankingDTO::isSemApoioAnterior).reversed()
                .thenComparing(MilitarRankingDTO::getDiasDeFolga).reversed()
                .thenComparing(MilitarRankingDTO::getNomeGuerra));

        Map<String, List<MilitarRankingDTO>> agrupado = new LinkedHashMap<>();
        agrupado.put("Sargentos", new ArrayList<>());
        agrupado.put("Cabos", new ArrayList<>());
        agrupado.put("Soldados EP", new ArrayList<>());
        agrupado.put("Soldados EV", new ArrayList<>());
        agrupado.put("Outros", new ArrayList<>());

        for (MilitarRankingDTO dto : dtos) {
            String posto = (dto.getPostoGraduacao() != null) ? dto.getPostoGraduacao().toLowerCase().trim() : "";
            if (posto.contains("sgt") || posto.contains("sargento") || posto.contains("sub") || posto.contains("st")) {
                agrupado.get("Sargentos").add(dto);
            } else if (posto.contains("cb") || posto.contains("cabo")) {
                agrupado.get("Cabos").add(dto);
            } else if (posto.contains("ev") || posto.contains("recruta") || posto.contains("aluno")) {
                agrupado.get("Soldados EV").add(dto);
            } else if (posto.contains("sd") || posto.contains("soldado")) {
                agrupado.get("Soldados EP").add(dto);
            } else {
                agrupado.get("Outros").add(dto);
            }
        }
        return agrupado;
    }

    @Transactional
    public void saveMissaoComSelecaoManual(MissaoDTO dto) {
        if (dto.getMilitaresEscaladosIds() == null || dto.getMilitaresEscaladosIds().isEmpty()) {
            throw new IllegalArgumentException("Nenhum militar selecionado.");
        }
        
        Missao missao = new Missao();
        // Copia propriedades ignorando as que precisam de tratamento especial
        BeanUtils.copyProperties(dto, missao, "id", "militaresEscaladosIds", "quantidadeRequerida");
        
        List<Militar> selecionados = militarRepository.findAllById(dto.getMilitaresEscaladosIds());
        missao.setMilitaresEscalados(selecionados);
        
        // --- CORREÇÃO: Seta a quantidade automaticamente ---
        missao.setQuantidadeRequerida(selecionados.size());
        
        LocalDate hoje = LocalDate.now();
        if (hoje.isBefore(missao.getDataInicio())) missao.setStatus("Programada");
        else if (hoje.isAfter(missao.getDataFim())) missao.setStatus("Concluída");
        else missao.setStatus("Em Andamento");

        Missao savedMissao = missaoRepository.save(missao);

        // Salvar histórico e Destino
        for (Militar m : selecionados) {
            Optional<MissaoHistorico> antigo = missaoHistoricoRepository.findByMilitarAndMissaoNome(m, dto.getNome());
            MissaoHistorico hist = antigo.orElse(new MissaoHistorico(null, m, dto.getNome(), dto.getDataFim()));
            if (hist.getId() == null || dto.getDataFim().isAfter(hist.getUltimaData())) {
                hist.setUltimaData(dto.getDataFim());
                missaoHistoricoRepository.save(hist);
            }
            
            DestinoMilitar dest = new DestinoMilitar();
            dest.setMilitar(m);
            dest.setTipoDestino("Missão");
            dest.setDetalhes(dto.getNome());
            dest.setIdOrigem(savedMissao.getId());
            // Converte LocalDate para LocalDateTime para o Destino (início do dia e fim do dia)
            dest.setDataHoraInicioPrevisto(dto.getDataInicio().atStartOfDay()); 
            dest.setDataHoraFimPrevisto(dto.getDataFim().atTime(23, 59));
            dest.setStatus("ATIVO");
            destinoRepository.save(dest);
        }
    }

    @Transactional(readOnly = true)
    public List<MissaoDTO> findAllMissoes() { 
        return missaoRepository.findAllByOrderByDataInicioDesc().stream().map(this::toDTO).collect(Collectors.toList()); 
    }

    @Transactional
    public void deleteMissao(Long id) { 
        Missao missao = missaoRepository.findById(id).orElse(null); 
        if(missao != null) { 
            destinoRepository.deleteByIdOrigemAndTipoDestino(id, "Missão"); 
            missaoRepository.deleteById(id); 
        } 
    }

    private MissaoDTO toDTO(Missao missao) { 
        MissaoDTO dto = new MissaoDTO(); 
        BeanUtils.copyProperties(missao, dto, "militaresEscalados"); 
        
        if (missao.getMilitaresEscalados() != null) { 
            String nomes = missao.getMilitaresEscalados().stream()
                .map(Militar::getNomeGuerra)
                .collect(Collectors.joining(", ")); 
            dto.setMilitaresEscaladosNomes(nomes); 
        } 
        
        String inicioStr = missao.getDataInicio().format(FORMATTER); 
        String fimStr = missao.getDataFim().format(FORMATTER); 
        dto.setPeriodo(inicioStr + " até " + fimStr); 
        return dto; 
    }
}