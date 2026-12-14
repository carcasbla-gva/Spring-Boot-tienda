package com.carcasbla.tienda.controller.admin;

import com.carcasbla.tienda.dto.TeamForm;
import com.carcasbla.tienda.model.Team;
import com.carcasbla.tienda.repository.TeamRepository;
import com.carcasbla.tienda.service.ImageStorageService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/team")
public class AdminTeamController {

    private final TeamRepository teamRepository;
    private final ImageStorageService imageStorage;

    public AdminTeamController(TeamRepository teamRepository, ImageStorageService imageStorage) {
        this.teamRepository = teamRepository;
        this.imageStorage = imageStorage;
    }

    @GetMapping({"", "/"})
    public String list(Model model) {
        model.addAttribute("team", teamRepository.findAllByOrderByIdAsc());
        return "admin/team";
    }

    @GetMapping("/new")
    public String create(Model model) {
        model.addAttribute("form", new TeamForm());
        model.addAttribute("isEdit", false);
        return "admin/team-form";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Long id, Model model) {
        Team member = teamRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        TeamForm form = new TeamForm();
        form.setId(member.getId());
        form.setName(member.getName());
        form.setDesignation(member.getDesignation());
        form.setCurrentPhoto(member.getPhoto());

        model.addAttribute("form", form);
        model.addAttribute("isEdit", true);
        return "admin/team-form";
    }

    @PostMapping("/save")
    public String save(@Valid @ModelAttribute("form") TeamForm form,
                       BindingResult binding,
                       Model model,
                       RedirectAttributes redirectAttributes) {

        model.addAttribute("isEdit", form.getId() != null);

        boolean noNewImage = form.getPhoto() == null || form.getPhoto().isEmpty();
        if (noNewImage && form.getId() == null) {
            binding.rejectValue("photo", "required", "La imagen es obligatoria");
        }

        if (binding.hasErrors()) {
            return "admin/team-form";
        }

        Team member = form.getId() != null
                ? teamRepository.findById(form.getId())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND))
                : new Team();

        try {
            String stored = imageStorage.store(form.getPhoto());
            if (stored != null) {
                if (member.getPhoto() != null && !member.getPhoto().equals(stored)) {
                    imageStorage.delete(member.getPhoto());
                }
                member.setPhoto(stored);
            }
        } catch (IllegalArgumentException ex) {
            binding.rejectValue("photo", "invalid", ex.getMessage());
            return "admin/team-form";
        }

        if (member.getPhoto() == null) {
            binding.rejectValue("photo", "required", "La imagen es obligatoria");
            return "admin/team-form";
        }

        member.setName(form.getName().trim());
        member.setDesignation(form.getDesignation().trim());
        teamRepository.save(member);

        redirectAttributes.addFlashAttribute("message", "Miembro del equipo guardado correctamente");
        return "redirect:/admin/team";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        teamRepository.findById(id).ifPresent(member -> {
            imageStorage.delete(member.getPhoto());
            teamRepository.delete(member);
        });
        redirectAttributes.addFlashAttribute("message", "Miembro del equipo eliminado");
        return "redirect:/admin/team";
    }
}
