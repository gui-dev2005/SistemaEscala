package sistema.sargenteacao.eb.controller;

import sistema.sargenteacao.eb.dto.AusenciaDTO;
import sistema.sargenteacao.eb.dto.MilitarDTO;
import sistema.sargenteacao.eb.service.AusenciaService;
import sistema.sargenteacao.eb.service.CadastroService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.validation.Valid;
import java.util.List;

@Controller
@RequestMapping("/ausentes")
public class AusenciaController {

    @Autowired
    private AusenciaService ausenciaService;

    @Autowired
    private CadastroService cadastroService; // Para buscar a lista de militares para o dropdown

    /**
     * Mapeia para /ausentes e exibe a página.
     */
    @GetMapping
    public String listarAusencias(Model model) {
        // 1. Busca lista de ausências
        List<AusenciaDTO> ausencias = ausenciaService.findAllAusencias();
        model.addAttribute("ausencias", ausencias);

        // 2. Busca militares para o dropdown
        List<MilitarDTO> militares = cadastroService.findAllMilitares();
        model.addAttribute("militares", militares);

        // 3. Inicializa o DTO para o formulário
        if (!model.containsAttribute("ausenciaDTO")) {
            model.addAttribute("ausenciaDTO", new AusenciaDTO());
        }

        return "ausentes"; // Retorna o arquivo HTML
    }
    
    /**
     * Salva a nova ausência e dispara a lógica de substituição.
     */
    @PostMapping("/salvar")
    public String salvarAusencia(@Valid @ModelAttribute("ausenciaDTO") AusenciaDTO ausenciaDTO, 
                                 BindingResult result, 
                                 RedirectAttributes attributes) {
        
        if (result.hasErrors()) {
            attributes.addFlashAttribute("org.springframework.validation.BindingResult.ausenciaDTO", result);
            attributes.addFlashAttribute("ausenciaDTO", ausenciaDTO);
            attributes.addFlashAttribute("mensagemErro", "Erro de validação ao salvar a ausência. Verifique todos os campos.");
            return "redirect:/ausentes";
        }
        
        try {
            AusenciaDTO savedAusencia = ausenciaService.saveAusencia(ausenciaDTO);
            attributes.addFlashAttribute("mensagemSucesso", 
                "Ausência de " + savedAusencia.getNomeMilitar() + " registrada. " + savedAusencia.getFeedbackSubstituicao());
        } catch (IllegalArgumentException e) {
            attributes.addFlashAttribute("mensagemErro", "Erro: " + e.getMessage());
        } catch (Exception e) {
            attributes.addFlashAttribute("mensagemErro", "Erro interno ao salvar a ausência.");
        }

        return "redirect:/ausentes";
    }
    
    /**
     * Deleta uma ausência.
     */
    @GetMapping("/excluir/{id}")
    public String excluirAusencia(@PathVariable Long id, RedirectAttributes attributes) {
        try {
            ausenciaService.deleteAusencia(id);
            attributes.addFlashAttribute("mensagemSucesso", "Ausência excluída e escala de serviço revertida (se aplicável).");
        } catch (Exception e) {
            attributes.addFlashAttribute("mensagemErro", "Erro ao excluir a ausência: " + e.getMessage());
        }
        return "redirect:/ausentes";
    }
}