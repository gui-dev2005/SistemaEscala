package sistema.sargenteacao.eb.service;

import sistema.sargenteacao.eb.dto.ApoioDTO;
import sistema.sargenteacao.eb.dto.MilitarRankingDTO;
import sistema.sargenteacao.eb.model.*;
import sistema.sargenteacao.eb.repository.*;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ApoioService {

    @Autowired private ApoioRepository apoioRepository;
    @Autowired private MilitarRepository militarRepository;
    @Autowired private EscalaRepository escalaRepository;
    @Autowired private AusenciaRepository ausenciaRepository;
    @Autowired private ApoioHistoricoRepository apoioHistoricoRepository;
    @Autowired private DestinoRepository destinoRepository;

    private static final LocalDate DATA_INICIO_FILA = LocalDate.of(1900, 1, 1);

    @Transactional
    public void gerarApoioAutomatico(ApoioDTO dto) {
        if (dto.getDataInicio() == null || dto.getDataFim() == null) throw new IllegalArgumentException("Datas inválidas.");

        System.out.println("\n====== INICIANDO GERAÇÃO (LIMPEZA PROFUNDA) ======");

        // 1. LIMPEZA TOTAL (Visual + Memória)
        // Isso impede que testes antigos contaminem a geração atual
        limparPeriodoCompleto(dto.getDataInicio(), dto.getDataFim());

        // 2. Carrega Militares
        List<Militar> todosMilitares = militarRepository.findAll();
        
        // 3. Mapa de Datas (Carrega apenas o passado REAL)
        Map<Long, LocalDate> mapaUltimaData = carregarMapaHistoricoAte(dto.getDataInicio().minusDays(1));

        List<Apoio> apoiosParaSalvar = new ArrayList<>();

        // Loop Dias
        for (LocalDate dataAtual = dto.getDataInicio(); !dataAtual.isAfter(dto.getDataFim()); dataAtual = dataAtual.plusDays(1)) {
            
            System.out.println("\n   >>> Dia: " + dataAtual);
            
            // DEBUG: Verifique se o Barcellos está sujo no mapa
            // Procure pelo ID do Barcellos no console se precisar
            // System.out.println("   MAPA ESTADO ATUAL: " + mapaUltimaData);

            // A. Ordenação (Mais Folga > Mais Jovem)
            final Map<Long, LocalDate> refDatas = new HashMap<>(mapaUltimaData);
            todosMilitares.sort((m1, m2) -> {
                LocalDate d1 = refDatas.getOrDefault(m1.getId(), DATA_INICIO_FILA);
                LocalDate d2 = refDatas.getOrDefault(m2.getId(), DATA_INICIO_FILA);
                int comp = d1.compareTo(d2); 
                if (comp != 0) return comp; // Quem tem data menor (1900) vem primeiro
                
                // Critério: Mais jovem primeiro (Data Nascimento MAIOR)
                LocalDate n1 = m1.getDataNascimento() != null ? m1.getDataNascimento() : LocalDate.MIN;
                LocalDate n2 = m2.getDataNascimento() != null ? m2.getDataNascimento() : LocalDate.MIN;
                return n2.compareTo(n1); 
            });

            // DEBUG FILA
            if(!todosMilitares.isEmpty()) {
                Militar m1 = todosMilitares.get(0);
                System.out.println("      TOPO DA FILA: " + m1.getNomeGuerra() + " (Última: " + refDatas.getOrDefault(m1.getId(), DATA_INICIO_FILA) + ")");
            }

            List<Militar> escaladosHoje = new ArrayList<>();
            int vagasSgt = dto.getQtdSargentos() != null ? dto.getQtdSargentos() : 0;
            int vagasCb = dto.getQtdCabos() != null ? dto.getQtdCabos() : 0;
            int vagasSd = dto.getQtdSoldados() != null ? dto.getQtdSoldados() : 0;

            // B. Seleção
            for (Militar candidato : todosMilitares) {
                if (vagasSgt <= 0 && vagasCb <= 0 && vagasSd <= 0) break;

                // TRAVA 1: Ausência
                if (ausenciaRepository.isMilitarAusenteEmData(candidato.getId(), dataAtual)) {
                    System.out.println("      [X] PULADO (Ausente): " + candidato.getNomeGuerra());
                    continue;
                }

                // TRAVA 2: Serviço (Hoje ou Ontem)
                if (escalaRepository.existsByMilitarIdAndDataServico(candidato.getId(), dataAtual) ||
                    escalaRepository.existsByMilitarIdAndDataServico(candidato.getId(), dataAtual.minusDays(1))) {
                    System.out.println("      [X] PULADO (Serviço): " + candidato.getNomeGuerra());
                    continue;
                }

                // TRAVA 3: Dobra de Apoio (Trabalhou ontem)
                LocalDate ultima = mapaUltimaData.getOrDefault(candidato.getId(), DATA_INICIO_FILA);
                if (ultima.isEqual(dataAtual.minusDays(1))) {
                    System.out.println("      [X] PULADO (Descanso Apoio): " + candidato.getNomeGuerra());
                    continue;
                }
                if (ultima.isEqual(dataAtual)) continue; // Já escalado hoje

                // Encaixe
                boolean escalou = false;
                String p = candidato.getPostoGraduacao() != null ? candidato.getPostoGraduacao().toLowerCase() : "";

                if (containsAny(p, "sgt", "sub", "st", "sargento") && vagasSgt > 0) {
                    escaladosHoje.add(candidato); vagasSgt--; escalou = true;
                } else if (containsAny(p, "cb", "cabo") && vagasCb > 0) {
                    escaladosHoje.add(candidato); vagasCb--; escalou = true;
                } else if (containsAny(p, "sd", "soldado", "ev", "ep", "rec", "al") && vagasSd > 0) {
                    escaladosHoje.add(candidato); vagasSd--; escalou = true;
                }

                if (escalou) {
                    mapaUltimaData.put(candidato.getId(), dataAtual);
                    saveOrUpdateHistorico(candidato, dto.getNome(), dataAtual);
                    System.out.println("      [V] ESCALADO: " + candidato.getNomeGuerra());
                }
            }

            // SALVA
            if (!escaladosHoje.isEmpty()) {
                Apoio apoio = new Apoio();
                apoio.setNome(dto.getNome());
                apoio.setDataInicio(dataAtual);
                apoio.setDataFim(dataAtual);
                apoio.setQuantidadeRequerida(escaladosHoje.size());
                apoio.setMilitaresEscalados(new ArrayList<>(escaladosHoje));
                apoio.setStatus("Futuro");
                apoiosParaSalvar.add(apoio);

                for (Militar m : escaladosHoje) {
                    criarDestino(m, dto.getNome(), dataAtual);
                }
            }
        }
        
        apoioRepository.saveAll(apoiosParaSalvar);
        System.out.println("====== FIM ======\n");
    }

    // =========================================================================
    // MÉTODOS AUXILIARES (CORRIGIDOS)
    // =========================================================================

    private void limparPeriodoCompleto(LocalDate inicio, LocalDate fim) {
        // 1. Limpa APOIOS visuais
        List<Apoio> velhos = apoioRepository.findAll().stream()
            .filter(a -> !a.getDataInicio().isBefore(inicio) && !a.getDataInicio().isAfter(fim))
            .collect(Collectors.toList());
        
        for (Apoio a : velhos) {
            destinoRepository.deleteByIdOrigemAndTipoDestino(a.getId(), "Apoio");
            apoioRepository.delete(a);
        }
        
        // 2. Limpa HISTÓRICO (Memória Fantasma) - NOVO!
        // Remove qualquer registro de "última vez que trabalhou" se cair neste período futuro que estamos recalculando
        List<ApoioHistorico> historicosSujos = apoioHistoricoRepository.findAll().stream()
            .filter(h -> h.getUltimaData() != null && !h.getUltimaData().isBefore(inicio) && !h.getUltimaData().isAfter(fim))
            .collect(Collectors.toList());
        
        for (ApoioHistorico h : historicosSujos) {
            // Reseta para 1900 para não prejudicar o militar
            h.setUltimaData(DATA_INICIO_FILA); 
            apoioHistoricoRepository.save(h);
            System.out.println("   [LIMPEZA] Histórico resetado para: " + h.getMilitar().getNomeGuerra());
        }

        apoioRepository.flush();
    }

    private Map<Long, LocalDate> carregarMapaHistoricoAte(LocalDate dataLimiteLeitura) {
        Map<Long, LocalDate> mapa = new HashMap<>();
        
        // Carrega histórico do banco
        List<ApoioHistorico> historicos = apoioHistoricoRepository.findAll();
        for (ApoioHistorico h : historicos) {
            // Só aceita datas ATÉ ontem. Futuro é ignorado.
            if (h.getUltimaData() != null && !h.getUltimaData().isAfter(dataLimiteLeitura)) {
                atualizarMapaSeMaior(mapa, h.getMilitar().getId(), h.getUltimaData());
            }
        }
        
        // Reforço com Apoios reais (caso histórico tenha falhado)
        List<Apoio> apoios = apoioRepository.findAll();
        for (Apoio a : apoios) {
            if (!a.getDataInicio().isAfter(dataLimiteLeitura)) {
                for (Militar m : a.getMilitaresEscalados()) {
                    atualizarMapaSeMaior(mapa, m.getId(), a.getDataInicio());
                }
            }
        }
        return mapa;
    }

    private void atualizarMapaSeMaior(Map<Long, LocalDate> mapa, Long id, LocalDate novaData) {
        LocalDate atual = mapa.getOrDefault(id, DATA_INICIO_FILA);
        if (novaData.isAfter(atual)) mapa.put(id, novaData);
    }

    private void saveOrUpdateHistorico(Militar m, String nomeApoio, LocalDate data) {
        ApoioHistorico hist = apoioHistoricoRepository.findByMilitarAndApoioNome(m, nomeApoio)
                .orElse(new ApoioHistorico());
        if (hist.getId() == null) {
            hist.setMilitar(m);
            hist.setApoioNome(nomeApoio);
            hist.setUltimaData(DATA_INICIO_FILA);
        }
        if (data.isAfter(hist.getUltimaData())) {
            hist.setUltimaData(data);
            apoioHistoricoRepository.save(hist);
        }
    }

    private void criarDestino(Militar m, String nome, LocalDate data) {
        try { destinoRepository.deleteByIdOrigemAndTipoDestino(null, "Apoio" + m.getId() + data); } catch (Exception e) {}
        DestinoMilitar d = new DestinoMilitar();
        d.setMilitar(m);
        d.setTipoDestino("Apoio");
        d.setDetalhes(nome);
        d.setDataHoraInicioPrevisto(data.atStartOfDay());
        d.setDataHoraFimPrevisto(data.plusDays(1).atStartOfDay());
        d.setStatus("ATIVO");
        destinoRepository.save(d);
    }

    private boolean containsAny(String str, String... parts) {
        if (str == null) return false;
        for (String p : parts) if (str.contains(p)) return true;
        return false;
    }

    // CONTROLLER METHODS
    @Transactional(readOnly = true)
    public Map<String, List<MilitarRankingDTO>> getRankingDisponiveis(LocalDate inicio, LocalDate fim) { return new HashMap<>(); }
    
    @Transactional
    public List<ApoioDTO> findAllApoios() {
        return apoioRepository.findAllByOrderByDataInicioDesc().stream().map(a -> {
            ApoioDTO dto = new ApoioDTO();
            BeanUtils.copyProperties(a, dto, "militaresEscalados");
            if (a.getMilitaresEscalados() != null) {
                dto.setMilitaresEscaladosNomes(a.getMilitaresEscalados().stream().map(Militar::getNomeGuerra).collect(Collectors.joining(", ")));
            }
            return dto;
        }).collect(Collectors.toList());
    }
    
    @Transactional
    public void deleteApoio(Long id) {
        if (apoioRepository.existsById(id)) {
            destinoRepository.deleteByIdOrigemAndTipoDestino(id, "Apoio");
            apoioRepository.deleteById(id);
        }
    }
    
    @Transactional
    public void saveApoioComSelecaoManual(ApoioDTO dto) {
        if (dto.getMilitaresSelecionadosIds() == null || dto.getMilitaresSelecionadosIds().isEmpty()) return;
        List<Militar> selecionados = militarRepository.findAllById(dto.getMilitaresSelecionadosIds());
        Apoio apoio = new Apoio();
        BeanUtils.copyProperties(dto, apoio, "id", "militaresEscalados");
        apoio.setMilitaresEscalados(selecionados);
        apoio.setQuantidadeRequerida(selecionados.size());
        apoio.setStatus("Ativo");
        apoioRepository.save(apoio);
        for (Militar m : selecionados) {
            saveOrUpdateHistorico(m, dto.getNome(), dto.getDataInicio());
            criarDestino(m, dto.getNome(), dto.getDataInicio());
        }
    }
}