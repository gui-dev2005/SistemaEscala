package sistema.sargenteacao.eb.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityNotFoundException;
import sistema.sargenteacao.eb.dto.EscalaDTO;
import sistema.sargenteacao.eb.dto.EscalaDTO.MilitarEscaladoDTO;
import sistema.sargenteacao.eb.model.*;
import sistema.sargenteacao.eb.repository.*;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class EscalaService {

    @Autowired private EscalaRepository escalaRepository;
    @Autowired private TipoServicoRepository tipoServicoRepository;
    @Autowired private MilitarRepository militarRepository;
    @Autowired private AusenciaRepository ausenciaRepository;
    @Autowired @Lazy private AusenciaService ausenciaService;
    @Autowired private EscalaHistoricoRepository escalaHistoricoRepository;
    @Autowired private DestinoRepository destinoRepository;
    @Autowired private RestricaoServicoRepository restricaoServicoRepository;

    private static final DateTimeFormatter FORMATADOR_DATA = DateTimeFormatter.ofPattern("dd/MM");
    private static final LocalDate DATA_INICIO_FILA = LocalDate.of(1900, 1, 1);

    @Transactional
    public void limparEscala(LocalDate dataInicio, LocalDate dataFim) {
        if (dataInicio == null || dataFim == null) return;
        List<Escala> escalasParaRemover = escalaRepository.findByDataServicoBetweenOrderByDataServicoAsc(dataInicio, dataFim);
        if (!escalasParaRemover.isEmpty()) {
            for (Escala e : escalasParaRemover) {
                destinoRepository.deleteByIdOrigemAndTipoDestino(e.getId(), "Serviço");
            }
            escalaRepository.deleteAll(escalasParaRemover);
            escalaRepository.flush(); 
        }
    }

    @Transactional(readOnly = true)
    public EscalaDTO loadInitialData(LocalDate dataBase) {
         LocalDate inicioSemana = dataBase.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
         LocalDate fimSemana = dataBase.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
         List<Escala> escalasDaSemana = escalaRepository.findByDataServicoBetweenOrderByDataServicoAsc(inicioSemana, fimSemana);
         Map<LocalDate, Map<String, List<MilitarEscaladoDTO>>> escalaCompletaMap = transformarListaDeScalasEmMapa(escalasDaSemana, inicioSemana, fimSemana);
         
         EscalaDTO dto = new EscalaDTO();
         dto.setPeriodoDescricao(inicioSemana.format(FORMATADOR_DATA) + " a " + fimSemana.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
         dto.setEscalaCompleta(escalaCompletaMap);
         
         // === LÓGICA DE VISUALIZAÇÃO ===
         Map<String, Boolean> manualVermelha = new HashMap<>();
         List<EscalaHistorico> historicos = escalaHistoricoRepository.findAll(); 

         for (LocalDate d = inicioSemana; !d.isAfter(fimSemana); d = d.plusDays(1)) {
             final LocalDate diaAnalise = d;
             boolean visualmenteVermelha = false;

             // 1. Prioridade: O que diz o histórico salvo na geração?
             boolean existeEscalaVermelha = historicos.stream()
                 .anyMatch(h -> h.getUltimaData().equals(diaAnalise) && "VERMELHA".equalsIgnoreCase(h.getTipoEscala()));
             
             boolean existeEscalaPreta = historicos.stream()
                 .anyMatch(h -> h.getUltimaData().equals(diaAnalise) && "PRETA".equalsIgnoreCase(h.getTipoEscala()));

             if (existeEscalaVermelha) {
                 visualmenteVermelha = true; 
             } else if (existeEscalaPreta) {
                 visualmenteVermelha = false;
             } else {
                 // 2. Fallback somente se não houver dados históricos (ex: visualizando semana futura vazia)
                 if (d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY) {
                     visualmenteVermelha = true;
                 }
             }

             manualVermelha.put(d.toString(), visualmenteVermelha);
         }
         
         dto.setManualVermelha(manualVermelha);
         dto.setHolidays(new HashSet<>());
         return dto;
    }

    @Transactional
    public void gerarEscala(EscalaDTO escalaDTO) {
        System.out.println("\n====== INICIANDO GERAÇÃO (CORRIGIDO) ======");
        LocalDate dataInicioGeracao = escalaDTO.getDataInicio();
        LocalDate dataFimGeracao = escalaDTO.getDataFim();

        limparEscala(dataInicioGeracao, dataFimGeracao);

        List<TipoServico> servicosSelecionados = tipoServicoRepository.findAllById(escalaDTO.getServicosSelecionadosIds());
        List<Escala> novasEscalas = new ArrayList<>(); 
        
        Set<Long> militaresSomenteVermelha = restricaoServicoRepository.findByTipoRestricao("SOMENTE_VERMELHA")
            .stream().map(restricao -> restricao.getMilitar().getId()).collect(Collectors.toSet());

        Map<Long, LocalDate> mapaUltimaDataPreta = carregarMapaUltimasDatas("PRETA", dataInicioGeracao.minusDays(1));
        Map<Long, LocalDate> mapaUltimaDataVermelha = carregarMapaUltimasDatas("VERMELHA", dataInicioGeracao.minusDays(1));
        Map<Long, LocalDate> mapaUltimaDataGeral = carregarMapaGeral(dataInicioGeracao.minusDays(1));

        for (LocalDate dataAtual = dataInicioGeracao; !dataAtual.isAfter(dataFimGeracao); dataAtual = dataAtual.plusDays(1)) {
            final LocalDate dataProcessamento = dataAtual; 
            String dataKey = dataProcessamento.toString();
            
            // Logica: Se veio marcado no HTML, é vermelha. Senão, é preta.
            boolean isVermelha = false; 
            if (escalaDTO.getManualVermelha() != null && Boolean.TRUE.equals(escalaDTO.getManualVermelha().get(dataKey))) {
                isVermelha = true;
            }

            Set<Long> jaEscaladosHoje = new HashSet<>();
            Map<Long, LocalDate> mapaPrincipal = isVermelha ? mapaUltimaDataVermelha : mapaUltimaDataPreta;

            for (TipoServico servico : servicosSelecionados) {
                int vagasPreenchidas = 0;
                List<Militar> candidatos = new ArrayList<>(servico.getMilitaresElegiveis());
                
                final boolean diaVermelhoFinal = isVermelha;
                candidatos.removeIf(m -> {
                    if (jaEscaladosHoje.contains(m.getId())) return true;
                    if (ausenciaRepository.isMilitarAusenteEmData(m.getId(), dataProcessamento)) return true;
                    // Se for PRETA, tira quem só faz VERMELHA. Se for VERMELHA, todos podem.
                    if (!diaVermelhoFinal && militaresSomenteVermelha.contains(m.getId())) return true;
                    return false;
                });

                candidatos.sort((m1, m2) -> {
                    LocalDate d1 = mapaPrincipal.getOrDefault(m1.getId(), DATA_INICIO_FILA);
                    LocalDate d2 = mapaPrincipal.getOrDefault(m2.getId(), DATA_INICIO_FILA);
                    int comp = d1.compareTo(d2);
                    if (comp != 0) return comp;

                    LocalDate g1 = mapaUltimaDataGeral.getOrDefault(m1.getId(), DATA_INICIO_FILA);
                    LocalDate g2 = mapaUltimaDataGeral.getOrDefault(m2.getId(), DATA_INICIO_FILA);
                    int compGlobal = g1.compareTo(g2);
                    if (compGlobal != 0) return compGlobal;
                    
                    LocalDate inc1 = m1.getDataIncorporacao() != null ? m1.getDataIncorporacao() : LocalDate.MIN;
                    LocalDate inc2 = m2.getDataIncorporacao() != null ? m2.getDataIncorporacao() : LocalDate.MIN;
                    return inc2.compareTo(inc1); 
                });

                int index = 0;
                while (vagasPreenchidas < servico.getQuantidadeDiariaRequerida() && index < candidatos.size()) {
                    Militar escolhido = candidatos.get(index);
                    if (isMilitarEscaladoOntem(escolhido.getId(), dataProcessamento, novasEscalas)) {
                        index++;
                        continue;
                    }
                    addEscala(novasEscalas, escolhido, servico, dataProcessamento, null, jaEscaladosHoje, isVermelha);
                    vagasPreenchidas++;
                    mapaPrincipal.put(escolhido.getId(), dataProcessamento);
                    mapaUltimaDataGeral.put(escolhido.getId(), dataProcessamento);
                    index++;
                }
            }
        } 
        escalaRepository.saveAll(novasEscalas);
        gerarDestinos(novasEscalas);
    }

    // === MÉTODOS AUXILIARES ===

    @Transactional
    public String handleAusenciaCriada(Long militarAusenteId, LocalDate dataInicio, LocalDate dataFim) {
        List<Escala> escalasAfetadas = escalaRepository.findByMilitarIdAndDataServicoBetween(militarAusenteId, dataInicio, dataFim);
        if (escalasAfetadas.isEmpty()) return "Nenhuma escala afetada no período.";

        int operacoesRealizadas = 0;
        for (Escala escalaBuraco : escalasAfetadas) {
            destinoRepository.deleteByIdOrigemAndTipoDestino(escalaBuraco.getId(), "Serviço");
            escalaBuraco.setMilitar(null);
            escalaRepository.saveAndFlush(escalaBuraco); 
            preencherBuracoComCascata(escalaBuraco, dataFim.plusDays(10), militarAusenteId, dataFim); 
            operacoesRealizadas++;
        }
        resetarHistoricoParaPrioridade(militarAusenteId);
        return "Processo de reordenação concluído. Dias afetados: " + operacoesRealizadas;
    }

    private void preencherBuracoComCascata(Escala escalaVaga, LocalDate limiteData, Long militarAusenteId, LocalDate dataFimAusencia) {
        LocalDate dataBuraco = escalaVaga.getDataServico();
        TipoServico tipoServico = escalaVaga.getTipoServico();
        LocalDate proximoDia = dataBuraco.plusDays(1);

        if (dataBuraco.isAfter(dataFimAusencia)) {
            Militar militarOriginal = militarRepository.findById(militarAusenteId).orElse(null);
            if (militarOriginal != null && !escalaRepository.existsByMilitarIdAndDataServico(militarOriginal.getId(), dataBuraco.minusDays(1))) {
                escalaVaga.setMilitar(militarOriginal);
                escalaVaga.setObservacao("(Retorno de Baixa)");
                boolean isVermelha = verificarSeDiaEhVermelhoPeloHistorico(dataBuraco); 
                saveOrUpdateEscalaHistorico(militarOriginal, tipoServico, dataBuraco, isVermelha);
                Escala salva = escalaRepository.save(escalaVaga);
                DestinoMilitar d = criarDestinoDaEscala(salva);
                if(d != null) destinoRepository.save(d);
                return; 
            }
        }

        if (dataBuraco.isAfter(limiteData)) {
            taparComReserva(escalaVaga); 
            return;
        }

        Optional<Escala> escalaSeguinteOpt = escalaRepository.findByDataServicoAndTipoServicoAndMilitarIsNotNull(proximoDia, tipoServico);

        if (escalaSeguinteOpt.isPresent()) {
            Escala escalaSeguinte = escalaSeguinteOpt.get();
            Militar candidato = escalaSeguinte.getMilitar();
            boolean trabalhouOntem = escalaRepository.existsByMilitarIdAndDataServico(candidato.getId(), dataBuraco.minusDays(1));

            if (!trabalhouOntem) {
                escalaVaga.setMilitar(candidato);
                escalaVaga.setObservacao("(Antecipado)");
                boolean isVermelha = verificarSeDiaEhVermelhoPeloHistorico(dataBuraco);
                saveOrUpdateEscalaHistorico(candidato, tipoServico, dataBuraco, isVermelha);
                escalaRepository.save(escalaVaga);
                
                DestinoMilitar novoDestino = criarDestinoDaEscala(escalaVaga);
                if (novoDestino != null) destinoRepository.save(novoDestino);

                destinoRepository.deleteByIdOrigemAndTipoDestino(escalaSeguinte.getId(), "Serviço");
                escalaSeguinte.setMilitar(null);
                escalaRepository.saveAndFlush(escalaSeguinte);

                preencherBuracoComCascata(escalaSeguinte, limiteData, militarAusenteId, dataFimAusencia);
            } else {
                taparComReserva(escalaVaga);
            }
        } else {
            taparComReserva(escalaVaga);
        }
    }

    private void taparComReserva(Escala escalaVaga) {
        LocalDate data = escalaVaga.getDataServico();
        TipoServico tipo = escalaVaga.getTipoServico();
        boolean isVermelha = verificarSeDiaEhVermelhoPeloHistorico(data);
        Militar substituto = encontrarProximoDaFilaParaSubstituicao(tipo, data, isVermelha, -1L); 

        if (substituto != null) {
            escalaVaga.setMilitar(substituto);
            escalaVaga.setObservacao("(Substituição)");
            saveOrUpdateEscalaHistorico(substituto, tipo, data, isVermelha);
            Escala s = escalaRepository.save(escalaVaga);
            DestinoMilitar d = criarDestinoDaEscala(s);
            if(d != null) destinoRepository.save(d);
        } else {
            escalaVaga.setObservacao("(Vago - Falta efetivo)");
            escalaRepository.save(escalaVaga);
        }
    }

    private Militar encontrarProximoDaFilaParaSubstituicao(TipoServico servico, LocalDate data, boolean isVermelha, Long idIgnorado) {
        Map<Long, LocalDate> mapaPreta = carregarMapaUltimasDatas("PRETA", data); 
        Map<Long, LocalDate> mapaVermelha = carregarMapaUltimasDatas("VERMELHA", data);
        Map<Long, LocalDate> mapaGeral = carregarMapaGeral(data);
        Map<Long, LocalDate> mapaPrincipal = isVermelha ? mapaVermelha : mapaPreta;
        List<Militar> candidatos = new ArrayList<>(servico.getMilitaresElegiveis());
        
        Set<Long> idsTemp = new HashSet<>();
        if (!isVermelha) {
             try { idsTemp = restricaoServicoRepository.findByTipoRestricao("SOMENTE_VERMELHA").stream().map(r -> r.getMilitar().getId()).collect(Collectors.toSet()); } catch (Exception e) {}
        }
        final Set<Long> idsSomenteVermelha = idsTemp;

        candidatos.removeIf(m -> {
            if (m.getId().equals(idIgnorado)) return true;
            if (escalaRepository.existsByMilitarIdAndDataServico(m.getId(), data)) return true;
            if (ausenciaRepository.isMilitarAusenteEmData(m.getId(), data)) return true;
            if (!isVermelha && idsSomenteVermelha.contains(m.getId())) return true;
            return false;
        });

        candidatos.sort((m1, m2) -> {
            LocalDate d1 = mapaPrincipal.getOrDefault(m1.getId(), DATA_INICIO_FILA);
            LocalDate d2 = mapaPrincipal.getOrDefault(m2.getId(), DATA_INICIO_FILA);
            int comp = d1.compareTo(d2);
            if (comp != 0) return comp;
            LocalDate g1 = mapaGeral.getOrDefault(m1.getId(), DATA_INICIO_FILA);
            LocalDate g2 = mapaGeral.getOrDefault(m2.getId(), DATA_INICIO_FILA);
            int compGlobal = g1.compareTo(g2);
            if (compGlobal != 0) return compGlobal;
            LocalDate inc1 = m1.getDataIncorporacao() != null ? m1.getDataIncorporacao() : LocalDate.MIN;
            LocalDate inc2 = m2.getDataIncorporacao() != null ? m2.getDataIncorporacao() : LocalDate.MIN;
            return inc2.compareTo(inc1); 
        });

        for (Militar m : candidatos) {
            boolean trabalhouOntem = escalaRepository.existsByMilitarIdAndDataServico(m.getId(), data.minusDays(1));
            if (trabalhouOntem) continue; 
            return m; 
        }
        return null;
    }

    private void resetarHistoricoParaPrioridade(Long militarId) {
        try {
            List<EscalaHistorico> historicos = escalaHistoricoRepository.findByMilitarId(militarId);
            for (EscalaHistorico h : historicos) {
                h.setUltimaData(DATA_INICIO_FILA);
                escalaHistoricoRepository.save(h);
            }
        } catch (Exception e) { System.err.println("Erro reset: " + e.getMessage()); }
    }

    private Map<Long, LocalDate> carregarMapaUltimasDatas(String tipoEscalaAlvo, LocalDate dataLimite) {
        Map<Long, LocalDate> mapa = new HashMap<>();
        List<EscalaHistorico> historicos = escalaHistoricoRepository.findAll(); 
        for (EscalaHistorico h : historicos) {
            if (h.getTipoEscala() != null && h.getTipoEscala().equalsIgnoreCase(tipoEscalaAlvo)) {
                if (!h.getUltimaData().isAfter(dataLimite)) {
                     LocalDate atual = mapa.getOrDefault(h.getMilitar().getId(), DATA_INICIO_FILA);
                     if (h.getUltimaData().isAfter(atual)) mapa.put(h.getMilitar().getId(), h.getUltimaData());
                }
            }
        }
        return mapa;
    }

    private Map<Long, LocalDate> carregarMapaGeral(LocalDate dataLimite) {
        Map<Long, LocalDate> mapa = new HashMap<>();
        List<EscalaHistorico> historicos = escalaHistoricoRepository.findAll(); 
        for (EscalaHistorico h : historicos) {
            if (!h.getUltimaData().isAfter(dataLimite)) {
                 LocalDate atual = mapa.getOrDefault(h.getMilitar().getId(), DATA_INICIO_FILA);
                 if (h.getUltimaData().isAfter(atual)) mapa.put(h.getMilitar().getId(), h.getUltimaData());
            }
        }
        return mapa;
    }

    private void addEscala(List<Escala> escalas, Militar militar, TipoServico servico, LocalDate data, String obs, Set<Long> jaEscalados, boolean isVermelha) {
        Escala novaEscala = new Escala(null, data, militar, servico, obs);
        escalas.add(novaEscala);
        jaEscalados.add(militar.getId());
        saveOrUpdateEscalaHistorico(militar, servico, data, isVermelha);
    }

    // === CORREÇÃO PRINCIPAL AQUI ===
    private void saveOrUpdateEscalaHistorico(Militar militar, TipoServico servico, LocalDate data, boolean isVermelha) {
         if (militar == null || servico == null) return;
         String tipoEscala = isVermelha ? "VERMELHA" : "PRETA";
         
         EscalaHistorico hist = escalaHistoricoRepository.findByMilitarAndTipoServicoAndTipoEscala(militar, servico, tipoEscala)
            .orElse(new EscalaHistorico(null, militar, servico, data, tipoEscala));
         
         // REMOVIDO: A verificação de data antiga (!data.isBefore). 
         // Se estamos gerando agora, forçamos a atualização para que o front entenda que hoje é PRETA.
         hist.setUltimaData(data);
         hist.setTipoEscala(tipoEscala);
         escalaHistoricoRepository.save(hist);
    }

    private boolean verificarSeDiaEhVermelhoPeloHistorico(LocalDate data) {
         List<EscalaHistorico> historicos = escalaHistoricoRepository.findAll(); 
         boolean existeEscalaVermelha = historicos.stream().anyMatch(h -> h.getUltimaData().equals(data) && "VERMELHA".equalsIgnoreCase(h.getTipoEscala()));
         boolean existeEscalaPreta = historicos.stream().anyMatch(h -> h.getUltimaData().equals(data) && "PRETA".equalsIgnoreCase(h.getTipoEscala()));
         if (existeEscalaVermelha) return true;
         if (existeEscalaPreta) return false;
         return (data.getDayOfWeek() == DayOfWeek.SATURDAY || data.getDayOfWeek() == DayOfWeek.SUNDAY);
    }

    private boolean isMilitarEscaladoOntem(Long militarId, LocalDate dataHoje, List<Escala> novasEscalasEmMemoria) {
        LocalDate dataOntem = dataHoje.minusDays(1);
        boolean naMemoria = novasEscalasEmMemoria.stream()
            .anyMatch(e -> e.getDataServico().equals(dataOntem) && e.getMilitar() != null && e.getMilitar().getId().equals(militarId));
        if (naMemoria) return true;
        return escalaRepository.existsByMilitarIdAndDataServico(militarId, dataOntem);
    }

    private void gerarDestinos(List<Escala> escalasSalvas) {
        List<DestinoMilitar> novosDestinos = new ArrayList<>();
        for (Escala escalaSalva : escalasSalvas) {
            if (escalaSalva.getMilitar() != null) {
                 DestinoMilitar destino = criarDestinoDaEscala(escalaSalva);
                 if (destino != null) novosDestinos.add(destino);
            }
        }
        if (!novosDestinos.isEmpty()) { destinoRepository.saveAll(novosDestinos); }
    }

    private DestinoMilitar criarDestinoDaEscala(Escala escala) {
        if (escala.getMilitar() == null) return null;
        DestinoMilitar destino = new DestinoMilitar();
        destino.setMilitar(escala.getMilitar());
        destino.setTipoDestino("Serviço");
        destino.setDetalhes(escala.getTipoServico() != null ? escala.getTipoServico().getNome() : "Serviço Indefinido");
        LocalDateTime inicioPrevisto = escala.getDataServico().atTime(6, 0);
        LocalDateTime fimPrevisto = escala.getDataServico().plusDays(1).atTime(6, 0);
        destino.setDataHoraInicioPrevisto(inicioPrevisto);
        destino.setDataHoraFimPrevisto(fimPrevisto);
        destino.setStatus("PENDENTE_INICIO");
        destino.setIdOrigem(escala.getId());
        return destino;
    }

    private Map<LocalDate, Map<String, List<MilitarEscaladoDTO>>> transformarListaDeScalasEmMapa(List<Escala> escalas, LocalDate inicio, LocalDate fim) {
        Map<LocalDate, Map<String, List<MilitarEscaladoDTO>>> mapaFinal = new LinkedHashMap<>();
        for (LocalDate data = inicio; !data.isAfter(fim); data = data.plusDays(1)) {
            mapaFinal.putIfAbsent(data, new HashMap<>());
        }
        for (Escala escala : escalas) {
            if (escala.getMilitar() != null && escala.getTipoServico() != null) {
                Map<String, List<MilitarEscaladoDTO>> servicosDoDia = mapaFinal.computeIfAbsent(escala.getDataServico(), k -> new HashMap<>());
                MilitarEscaladoDTO dto = new MilitarEscaladoDTO(escala.getMilitar().getNomeGuerra(), escala.getObservacao(), escala.getId());
                servicosDoDia.computeIfAbsent(escala.getTipoServico().getNome(), k -> new ArrayList<>()).add(dto);
            }
        }
        return mapaFinal;
    }
    
    @Transactional
    public void handleAusenciaRemovida(Long militarOriginalId, LocalDate dataInicio, LocalDate dataFim) {
        Militar militarOriginal = militarRepository.findById(militarOriginalId).orElse(null); 
        if (militarOriginal == null) return;
        List<Escala> escalasVagas = escalaRepository.findVagasPorAusenciaNoPeriodo(dataInicio, dataFim);
        for (Escala escala : escalasVagas) {
             if (!escalaRepository.existsByMilitarIdAndDataServico(militarOriginalId, escala.getDataServico())) {
                 escala.setMilitar(militarOriginal);
                 escala.setObservacao(null);
                 Escala escalaSalva = escalaRepository.save(escala);
                 DestinoMilitar novoDestino = criarDestinoDaEscala(escalaSalva);
                 if (novoDestino != null) destinoRepository.save(novoDestino);
                 
                 boolean isVermelha = verificarSeDiaEhVermelhoPeloHistorico(escala.getDataServico());
                 saveOrUpdateEscalaHistorico(militarOriginal, escala.getTipoServico(), escala.getDataServico(), isVermelha);
             }
        }
    }
    
    @Transactional
    public String handleMilitarBaixado(Long escalaId) {
         LocalDateTime agora = LocalDateTime.now();
         Escala escalaOriginal = escalaRepository.findById(escalaId).orElseThrow(() -> new EntityNotFoundException("Escala não encontrada"));
         Militar militarOriginal = escalaOriginal.getMilitar();
         TipoServico tipoServico = escalaOriginal.getTipoServico();
         LocalDate dataServico = escalaOriginal.getDataServico();
         if (militarOriginal == null) throw new IllegalStateException("Esta escala já está vaga.");

         boolean isVermelha = verificarSeDiaEhVermelhoPeloHistorico(dataServico);
         Militar substituto = encontrarProximoDaFilaParaSubstituicao(tipoServico, dataServico, isVermelha, militarOriginal.getId());
         
         if (substituto == null) {
             escalaOriginal.setMilitar(null);
             escalaOriginal.setObservacao("(Vago por Baixa)");
             escalaRepository.save(escalaOriginal);
             return "Vago";
         }
         escalaOriginal.setMilitar(substituto);
         escalaOriginal.setObservacao("(Substituiu Baixa)");
         Escala escalaAtualizada = escalaRepository.save(escalaOriginal);
         saveOrUpdateEscalaHistorico(substituto, tipoServico, dataServico, isVermelha);
         
         DestinoMilitar novoDestino = criarDestinoDaEscala(escalaAtualizada);
         if (novoDestino != null) {
             novoDestino.setStatus("ATIVO"); novoDestino.setDataHoraInicioReal(agora); destinoRepository.save(novoDestino);
         }
         return substituto.getNomeGuerra() + " substituiu " + militarOriginal.getNomeGuerra();
    }
    
    @Transactional
    public void processarTroca(Long escalaId1, Long escalaId2) {
        Escala e1 = escalaRepository.findById(escalaId1).orElseThrow(() -> new EntityNotFoundException("Escala 1 não encontrada"));
        Escala e2 = escalaRepository.findById(escalaId2).orElseThrow(() -> new EntityNotFoundException("Escala 2 não encontrada"));
        Militar m1 = e1.getMilitar();
        Militar m2 = e2.getMilitar();
        e1.setMilitar(m2);
        e1.setObservacao((e1.getObservacao() != null ? e1.getObservacao() : "") + " (Troca c/ " + m1.getNomeGuerra() + ")");
        e2.setMilitar(m1);
        e2.setObservacao((e2.getObservacao() != null ? e2.getObservacao() : "") + " (Troca c/ " + m2.getNomeGuerra() + ")");
        escalaRepository.save(e1);
        escalaRepository.save(e2);
        
        boolean isV1 = verificarSeDiaEhVermelhoPeloHistorico(e1.getDataServico());
        saveOrUpdateEscalaHistorico(m2, e1.getTipoServico(), e1.getDataServico(), isV1);
        
        boolean isV2 = verificarSeDiaEhVermelhoPeloHistorico(e2.getDataServico());
        saveOrUpdateEscalaHistorico(m1, e2.getTipoServico(), e2.getDataServico(), isV2);
    }

    @Transactional
    public void processarVenda(Long escalaId, Long militarCompradorId) {
        Escala escala = escalaRepository.findById(escalaId).orElseThrow(() -> new EntityNotFoundException("Escala não encontrada"));
        Militar antigoTitular = escala.getMilitar();
        Militar novoTitular = militarRepository.findById(militarCompradorId).orElseThrow(() -> new EntityNotFoundException("Militar não encontrado"));
        escala.setMilitar(novoTitular);
        escala.setObservacao("(Venda/Subst: " + antigoTitular.getNomeGuerra() + ")");
        escalaRepository.save(escala);
        
        boolean isVermelha = verificarSeDiaEhVermelhoPeloHistorico(escala.getDataServico());
        saveOrUpdateEscalaHistorico(novoTitular, escala.getTipoServico(), escala.getDataServico(), isVermelha);
    }

    public List<Militar> listarCandidatosParaVenda(Long escalaId) {
        Escala escala = escalaRepository.findById(escalaId).orElse(null);
        if (escala == null) return Collections.emptyList();
        List<Militar> todosAtivos = militarRepository.findAllBySituacao("ATIVO");
        return todosAtivos.stream()
            .filter(m -> !m.getId().equals(escala.getMilitar().getId()))
            .filter(m -> !escalaRepository.existsByMilitarIdAndDataServico(m.getId(), escala.getDataServico()))
            .filter(m -> !escalaRepository.existsByMilitarIdAndDataServico(m.getId(), escala.getDataServico().minusDays(1)))
            .filter(m -> !escalaRepository.existsByMilitarIdAndDataServico(m.getId(), escala.getDataServico().plusDays(1)))
            .collect(Collectors.toList());
    }
    
    public List<Escala> listarCandidatosParaTroca(Long escalaIdOrigem) {
         Escala origem = escalaRepository.findById(escalaIdOrigem).orElse(null);
         if (origem == null) return Collections.emptyList();
         return escalaRepository.findByDataServicoBetweenOrderByDataServicoAsc(LocalDate.now(), origem.getDataServico().plusMonths(1))
                 .stream()
                 .filter(e -> !e.getId().equals(escalaIdOrigem))
                 .filter(e -> e.getMilitar() != null)
                 .collect(Collectors.toList());
    }
}