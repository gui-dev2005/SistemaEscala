package sistema.sargenteacao.eb.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.persistence.EntityNotFoundException;

import sistema.sargenteacao.eb.dto.EscalaDTO;
import sistema.sargenteacao.eb.model.Ausencia;
import sistema.sargenteacao.eb.model.Militar;
import sistema.sargenteacao.eb.model.TipoServico;
import sistema.sargenteacao.eb.model.Escala;
import sistema.sargenteacao.eb.service.ConfiguracaoService;
import sistema.sargenteacao.eb.service.EscalaService;
import sistema.sargenteacao.eb.repository.EscalaRepository;
import sistema.sargenteacao.eb.repository.MilitarRepository;
import sistema.sargenteacao.eb.repository.AusenciaRepository;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.stream.Collectors;
import java.util.Map;

@Controller
@RequestMapping("/escala")
public class EscalaController {

    @Autowired private EscalaService escalaService;
    @Autowired private ConfiguracaoService configuracaoService;
    @Autowired private EscalaRepository escalaRepository;
    @Autowired private MilitarRepository militarRepository;
    @Autowired private AusenciaRepository ausenciaRepository;

    @GetMapping
    public String exibirEscala(@RequestParam(name = "data", required = false)
                               @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataBase,
                               Model model) {

        LocalDate dataReferencia = (dataBase != null) ? dataBase : LocalDate.now();
        List<TipoServico> servicosDisponiveis = configuracaoService.findAllTiposServico(); 
        
        model.addAttribute("servicosDisponiveis", servicosDisponiveis);
        
        EscalaDTO escalaData = escalaService.loadInitialData(dataReferencia);
        model.addAttribute("escalaData", escalaData);
        model.addAttribute("todosOsServicos", servicosDisponiveis);
        model.addAttribute("semanaAnterior", dataReferencia.minusWeeks(1));
        model.addAttribute("semanaSeguinte", dataReferencia.plusWeeks(1));

        if (!model.containsAttribute("escalaDTO")) {
            model.addAttribute("escalaDTO", new EscalaDTO());
        }

        return "escala";
    }

    @PostMapping("/gerar")
    public String gerarEscala(EscalaDTO escalaDTO, RedirectAttributes attributes) {
        if (escalaDTO.getDataInicio() == null || escalaDTO.getDataFim() == null) {
            attributes.addFlashAttribute("mensagemErro", "Data de Início e Data de Fim são obrigatórias.");
            attributes.addFlashAttribute("escalaDTO", escalaDTO);
            return "redirect:/escala";
        }
        if (escalaDTO.getDataFim().isBefore(escalaDTO.getDataInicio())) {
            attributes.addFlashAttribute("mensagemErro", "A Data de Fim não pode ser anterior à Data de Início.");
            attributes.addFlashAttribute("escalaDTO", escalaDTO);
            return "redirect:/escala";
        }
        if (escalaDTO.getServicosSelecionadosIds() == null || escalaDTO.getServicosSelecionadosIds().isEmpty()) {
            attributes.addFlashAttribute("mensagemErro", "Selecione pelo menos um tipo de serviço para gerar a escala.");
            attributes.addFlashAttribute("escalaDTO", escalaDTO);
            return "redirect:/escala";
        }

        try {
            escalaService.gerarEscala(escalaDTO);
            attributes.addFlashAttribute("mensagemSucesso", "Escala gerada com sucesso!");
        } catch (Exception e) {
            attributes.addFlashAttribute("escalaDTO", escalaDTO);
            attributes.addFlashAttribute("mensagemErro", "Erro ao gerar a escala: " + e.getMessage());
            e.printStackTrace();
        }
        return "redirect:/escala?data=" + escalaDTO.getDataInicio().toString();
    }

    // --- NOVO MÉTODO: LIMPAR ESCALA ---
    @PostMapping("/limpar")
    public String limparEscala(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            RedirectAttributes attributes) {
        
        if (dataInicio == null || dataFim == null) {
            attributes.addFlashAttribute("mensagemErro", "Datas de Início e Fim são obrigatórias.");
            return "redirect:/escala";
        }
        if (dataFim.isBefore(dataInicio)) {
            attributes.addFlashAttribute("mensagemErro", "Data Fim não pode ser antes da Data Início.");
            return "redirect:/escala";
        }

        try {
            escalaService.limparEscala(dataInicio, dataFim);
            attributes.addFlashAttribute("mensagemSucesso", "Escala limpa com sucesso no período: " 
                + dataInicio.format(DateTimeFormatter.ofPattern("dd/MM")) + " a " 
                + dataFim.format(DateTimeFormatter.ofPattern("dd/MM")));
        } catch (Exception e) {
            attributes.addFlashAttribute("mensagemErro", "Erro ao limpar escala: " + e.getMessage());
            e.printStackTrace();
        }
        // Redireciona para a data onde a limpeza ocorreu
        return "redirect:/escala?data=" + dataInicio.toString();
    }

    @PostMapping("/ausencia/registrar")
    public String registrarAusencia(
            @RequestParam(required = false) Long militarId, 
            @RequestParam(required = false) Long escalaId, 
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            @RequestParam String motivo,
            RedirectAttributes attributes) {
        try {
            Militar militar = null;
            
            if (militarId != null) {
                militar = militarRepository.findById(militarId).orElse(null);
            }
            if (militar == null && escalaId != null) {
                Escala escala = escalaRepository.findById(escalaId).orElse(null);
                if (escala != null) {
                    militar = escala.getMilitar();
                }
            }

            if (militar == null) {
                throw new IllegalArgumentException("Não foi possível identificar o militar selecionado.");
            }
            
            if (dataFim.isBefore(dataInicio)) {
                throw new IllegalArgumentException("Data Fim menor que Data Início.");
            }

            Ausencia ausencia = new Ausencia();
            ausencia.setMilitar(militar);
            ausencia.setDataInicio(dataInicio);
            ausencia.setDataFim(dataFim);
            ausencia.setMotivo(motivo);
            ausenciaRepository.save(ausencia);

            String feedback = escalaService.handleAusenciaCriada(militar.getId(), dataInicio, dataFim);

            attributes.addFlashAttribute("mensagemSucesso", "Ausência registrada para " + militar.getNomeGuerra() + " e escala atualizada: " + feedback);

        } catch (Exception e) {
            attributes.addFlashAttribute("mensagemErro", "Erro ao registrar ausência: " + e.getMessage());
            e.printStackTrace();
        }

        return "redirect:/escala?data=" + dataInicio.toString();
    }
    
    @GetMapping("/api/candidatos-venda/{escalaId}")
    @ResponseBody
    public List<Map<String, Object>> getCandidatosVenda(@PathVariable Long escalaId) {
        return escalaService.listarCandidatosParaVenda(escalaId).stream().map(m -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", m.getId());
            map.put("nome", m.getPostoGraduacao() + " " + m.getNomeGuerra());
            return map;
        }).collect(Collectors.toList());
    }

    @GetMapping("/api/candidatos-troca/{escalaId}")
    @ResponseBody
    public List<Map<String, Object>> getCandidatosTroca(@PathVariable Long escalaId) {
        return escalaService.listarCandidatosParaTroca(escalaId).stream().map(e -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", e.getId());
            map.put("descricao", e.getDataServico().format(DateTimeFormatter.ofPattern("dd/MM")) + " - " + e.getMilitar().getNomeGuerra() + " (" + e.getTipoServico().getNome() + ")");
            return map;
        }).collect(Collectors.toList());
    }

    @PostMapping("/venda")
    public String realizarVenda(@RequestParam Long escalaId, @RequestParam Long substitutoId, RedirectAttributes attributes) {
        try {
            escalaService.processarVenda(escalaId, substitutoId);
            attributes.addFlashAttribute("mensagemSucesso", "Venda/Substituição realizada com sucesso!");
        } catch (Exception e) {
            attributes.addFlashAttribute("mensagemErro", "Erro na venda: " + e.getMessage());
        }
        return "redirect:/escala";
    }

    @PostMapping("/troca")
    public String realizarTroca(@RequestParam Long escalaIdOrigem, @RequestParam Long escalaIdDestino, RedirectAttributes attributes) {
        try {
            escalaService.processarTroca(escalaIdOrigem, escalaIdDestino);
            attributes.addFlashAttribute("mensagemSucesso", "Troca realizada com sucesso!");
        } catch (Exception e) {
            attributes.addFlashAttribute("mensagemErro", "Erro na troca: " + e.getMessage());
        }
        return "redirect:/escala";
    }
}