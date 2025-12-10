package sistema.sargenteacao.eb.controller;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import sistema.sargenteacao.eb.dto.MilitarRankingDTO;
import sistema.sargenteacao.eb.dto.MissaoDTO;
import sistema.sargenteacao.eb.service.MissaoService;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/missoes")
public class MissaoController {

    @Autowired private MissaoService missaoService;

    @GetMapping
    public String listarMissoes(Model model, @RequestParam(name = "successMsg", required = false) String successMsg) {
        model.addAttribute("missoes", missaoService.findAllMissoes());
        if (!model.containsAttribute("missaoDTO")) {
            model.addAttribute("missaoDTO", new MissaoDTO());
        }
        if (successMsg != null) model.addAttribute("mensagemSucesso", successMsg);
        return "missoes";
    }

    // --- CORREÇÃO: Recebe apenas DATA (yyyy-MM-dd) ---
    @GetMapping("/api/ranking-disponiveis")
    @ResponseBody
    public ResponseEntity<?> getRanking(
            @RequestParam("inicio") String inicioStr, 
            @RequestParam("fim") String fimStr) {
        
        try {
            // Padrão do input type="date" é yyyy-MM-dd
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
            LocalDate dataInicio = LocalDate.parse(inicioStr, formatter);
            LocalDate dataFim = LocalDate.parse(fimStr, formatter);

            Map<String, List<MilitarRankingDTO>> ranking = missaoService.getRankingDisponiveis(dataInicio, dataFim);
            return ResponseEntity.ok(ranking);
            
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().body("Erro ao processar datas. Use formato AAAA-MM-DD.");
        }
    }

    @PostMapping("/salvar")
    public String salvarMissao(@Valid @ModelAttribute("missaoDTO") MissaoDTO missaoDTO,
                               BindingResult result,
                               RedirectAttributes attributes) {

        // Validação lógica de datas
        if (missaoDTO.getDataFim() != null && missaoDTO.getDataInicio() != null && 
            missaoDTO.getDataFim().isBefore(missaoDTO.getDataInicio())) {
            result.rejectValue("dataFim", "error.data", "Data Fim menor que Início");
        }

        if (result.hasErrors()) {
            // Se houver erro, mostramos o que foi no console para debug
            result.getAllErrors().forEach(error -> System.out.println("Erro validação: " + error.toString()));
            
            attributes.addFlashAttribute("org.springframework.validation.BindingResult.missaoDTO", result);
            attributes.addFlashAttribute("missaoDTO", missaoDTO);
            attributes.addFlashAttribute("mensagemErro", "Erro de validação. Verifique se todos os campos estão preenchidos.");
            return "redirect:/missoes";
        }

        try {
            missaoService.saveMissaoComSelecaoManual(missaoDTO);
            attributes.addFlashAttribute("mensagemSucesso", "Missão salva com sucesso!");
        } catch (Exception e) {
            e.printStackTrace();
            attributes.addFlashAttribute("missaoDTO", missaoDTO);
            attributes.addFlashAttribute("mensagemErro", "Erro ao salvar: " + e.getMessage());
        }

        return "redirect:/missoes";
    }

    @PostMapping("/excluir/{id}")
    public String excluirMissao(@PathVariable Long id, RedirectAttributes attributes) {
        try {
            missaoService.deleteMissao(id);
            attributes.addFlashAttribute("mensagemSucesso", "Missão excluída.");
        } catch (Exception e) {
            attributes.addFlashAttribute("mensagemErro", "Erro ao excluir: " + e.getMessage());
        }
        return "redirect:/missoes";
    }
}