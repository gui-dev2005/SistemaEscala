package sistema.sargenteacao.eb.controller;

import sistema.sargenteacao.eb.dto.ApoioDTO;
import sistema.sargenteacao.eb.dto.MilitarDTO;
import sistema.sargenteacao.eb.dto.MilitarRankingDTO;
import sistema.sargenteacao.eb.service.ApoioService;
import sistema.sargenteacao.eb.service.CadastroService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.validation.Valid;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Controller
public class ApoioController {

    @Autowired private ApoioService apoioService;
    @Autowired private CadastroService cadastroService;

    @GetMapping("/apoios")
    public String listarApoios(Model model, @RequestParam(name = "successMsg", required = false) String successMsg) {
        List<ApoioDTO> apoios = apoioService.findAllApoios();
        model.addAttribute("apoios", apoios);
        
        // Mantém carregamento caso precise, mas o modal usa AJAX
        List<MilitarDTO> militares = cadastroService.findAllMilitares();
        model.addAttribute("militares", militares);

        if (!model.containsAttribute("apoioDTO")) {
            model.addAttribute("apoioDTO", new ApoioDTO());
        }
        if (successMsg != null && !successMsg.isEmpty()) {
            model.addAttribute("mensagemSucesso", successMsg);
        }
        return "apoio";
    }

    @GetMapping("/api/ranking-disponiveis")
    @ResponseBody
    public ResponseEntity<Map<String, List<MilitarRankingDTO>>> getRanking(
            @RequestParam LocalDate inicio, 
            @RequestParam LocalDate fim) {
        return ResponseEntity.ok(apoioService.getRankingDisponiveis(inicio, fim));
    }

    // --- MODO MANUAL ---
    @PostMapping("/apoios/salvar")
    public String salvarApoioManual(@Valid @ModelAttribute("apoioDTO") ApoioDTO apoioDTO,
                                BindingResult result,
                                RedirectAttributes attributes) {
        
        validarDatas(apoioDTO, result);

        if (result.hasErrors()) {
            return tratarErroValidacao(result, attributes, apoioDTO);
        }

        try {
            apoioService.saveApoioComSelecaoManual(apoioDTO);
            attributes.addFlashAttribute("mensagemSucesso", "Apoio Manual criado com sucesso!");
        } catch (Exception e) {
            return tratarErroExcecao(e, attributes, apoioDTO);
        }

        return "redirect:/apoios";
    }

    // --- MODO AUTOMÁTICO (CORRIGIDO O ERRO NULL POINTER) ---
    @PostMapping("/apoios/gerar-automatico")
    public String gerarApoioAutomatico(@Valid @ModelAttribute("apoioDTO") ApoioDTO apoioDTO,
                                       BindingResult result,
                                       RedirectAttributes attributes) {
        
        validarDatas(apoioDTO, result);
        
        // CORREÇÃO AQUI: Calculamos o total baseados nos inputs específicos
        int totalSolicitado = (apoioDTO.getQtdSargentos() == null ? 0 : apoioDTO.getQtdSargentos()) +
                              (apoioDTO.getQtdCabos() == null ? 0 : apoioDTO.getQtdCabos()) +
                              (apoioDTO.getQtdSoldados() == null ? 0 : apoioDTO.getQtdSoldados());

        // Agora validamos se o total calculado é zero
        if (totalSolicitado <= 0) {
            // Rejeita o valor globalmente ou em um campo específico
            attributes.addFlashAttribute("mensagemErro", "Erro: Informe a quantidade para pelo menos uma categoria (Sgt, Cb ou Sd).");
            return "redirect:/apoios";
        }

        if (result.hasErrors()) {
            return tratarErroValidacao(result, attributes, apoioDTO);
        }

        try {
            apoioService.gerarApoioAutomatico(apoioDTO);
            attributes.addFlashAttribute("mensagemSucesso", "Apoio Automático gerado! O sistema selecionou " + totalSolicitado + " militares.");
        } catch (Exception e) {
            return tratarErroExcecao(e, attributes, apoioDTO);
        }

        return "redirect:/apoios";
    }

    @PostMapping("/apoios/excluir/{id}")
    public String excluirApoio(@PathVariable Long id, RedirectAttributes attributes) {
         try {
            apoioService.deleteApoio(id);
            attributes.addFlashAttribute("mensagemSucesso", "Apoio excluído.");
        } catch (Exception e) {
            attributes.addFlashAttribute("mensagemErro", "Erro ao excluir: " + e.getMessage());
        }
        return "redirect:/apoios";
    }

    // --- AUXILIARES ---

    private void validarDatas(ApoioDTO dto, BindingResult result) {
        if (dto.getDataInicio() != null && dto.getDataFim() != null &&
            dto.getDataFim().isBefore(dto.getDataInicio())) {
            result.rejectValue("dataFim", "dataFim.invalida", "Data Fim não pode ser anterior à Data Início.");
        }
    }

    private String tratarErroValidacao(BindingResult result, RedirectAttributes attributes, ApoioDTO dto) {
        attributes.addFlashAttribute("org.springframework.validation.BindingResult.apoioDTO", result);
        attributes.addFlashAttribute("apoioDTO", dto);
        attributes.addFlashAttribute("mensagemErro", "Verifique os campos e tente novamente.");
        return "redirect:/apoios";
    }

    private String tratarErroExcecao(Exception e, RedirectAttributes attributes, ApoioDTO dto) {
        attributes.addFlashAttribute("apoioDTO", dto);
        attributes.addFlashAttribute("mensagemErro", "Erro: " + e.getMessage());
        e.printStackTrace();
        return "redirect:/apoios";
    }
}