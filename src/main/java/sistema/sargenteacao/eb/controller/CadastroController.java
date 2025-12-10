package sistema.sargenteacao.eb.controller;

import sistema.sargenteacao.eb.service.CadastroService;
import sistema.sargenteacao.eb.dto.MilitarDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import jakarta.validation.Valid;

import java.util.List;

@Controller
@RequestMapping("/cadastro")
public class CadastroController {

    @Autowired
    private CadastroService cadastroService;

    @GetMapping("/militares")
    public String listarMilitares(
            @RequestParam(required = false) String tipo, // Mantido na URL mas ignorado na lógica
            @RequestParam(required = false) Integer ano,
            @RequestParam(required = false) String ordem,
            Model model) {

        // O Service ignora o parametro 'tipo' agora
        List<MilitarDTO> militares = cadastroService.findMilitaresFiltradosOrdenados(tipo, ano, ordem);
        
        model.addAttribute("militares", militares);
        // removemos o model.addAttribute("filtroTipo", tipo); pois não existe mais no front
        model.addAttribute("filtroAno", ano);
        model.addAttribute("ordemAtual", ordem);

        if (!model.containsAttribute("militarDTO")) {
            model.addAttribute("militarDTO", new MilitarDTO());
        }
        model.addAttribute("showModal", model.containsAttribute("org.springframework.validation.BindingResult.militarDTO"));

        return "cadastro-militares";
    }

    @PostMapping("/salvar")
    public String salvarMilitar(@Valid @ModelAttribute("militarDTO") MilitarDTO militarDTO,
                                BindingResult result,
                                RedirectAttributes attributes) {
        if (result.hasErrors()) {
            attributes.addFlashAttribute("org.springframework.validation.BindingResult.militarDTO", result);
            attributes.addFlashAttribute("militarDTO", militarDTO);
            attributes.addFlashAttribute("mensagemErro", "Erro de validação ao salvar militar.");
            return "redirect:/cadastro/militares";
        }
        try {
            cadastroService.saveMilitar(militarDTO);
            attributes.addFlashAttribute("mensagemSucesso", "Militar salvo com sucesso!");
        } catch (IllegalArgumentException e) {
            attributes.addFlashAttribute("militarDTO", militarDTO);
            attributes.addFlashAttribute("mensagemErro", "Erro: " + e.getMessage());
            return "redirect:/cadastro/militares";
        } catch (Exception e) {
             attributes.addFlashAttribute("militarDTO", militarDTO);
            attributes.addFlashAttribute("mensagemErro", "Erro interno ao salvar militar.");
             return "redirect:/cadastro/militares";
        }
        return "redirect:/cadastro/militares";
    }

    @PostMapping("/delete/{id}")
    public String deletarMilitar(@PathVariable Long id, RedirectAttributes attributes) {
         try {
            cadastroService.deleteMilitar(id);
            attributes.addFlashAttribute("mensagemSucesso", "Militar excluído com sucesso.");
         } catch (DataIntegrityViolationException e) {
            attributes.addFlashAttribute("mensagemErro", "Erro: " + e.getMessage());
         } catch (IllegalArgumentException e) { 
             attributes.addFlashAttribute("mensagemErro", "Erro: " + e.getMessage());
         } catch (Exception e) { 
            attributes.addFlashAttribute("mensagemErro", "Erro ao excluir militar: " + e.getMessage());
            e.printStackTrace(); 
        }
        return "redirect:/cadastro/militares";
    }

    @GetMapping("/api/militares/{id}")
    @ResponseBody
    public ResponseEntity<MilitarDTO> getMilitarParaEdicao(@PathVariable Long id) {
       try {
            MilitarDTO militarDTO = cadastroService.findMilitarById(id);
            return ResponseEntity.ok(militarDTO);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
             e.printStackTrace();
             return ResponseEntity.internalServerError().build();
        }
    }
}