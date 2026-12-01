package com.iams.web.admin;

import com.iams.domain.AppRole;
import com.iams.domain.Permission;
import com.iams.repo.AppRoleRepository;
import com.iams.security.AdminBootstrap;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Which screens each role may use. Enforced on the server, not by hiding buttons. */
@Controller
@RequestMapping("/access-rights")
public class AccessRightsController {

    private final AppRoleRepository roles;

    public AccessRightsController(AppRoleRepository roles) {
        this.roles = roles;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("roles", roles.findAll(Sort.by("name")));
        model.addAttribute("permissions", Permission.values());
        model.addAttribute("adminRole", AdminBootstrap.ADMIN_ROLE);
        return "admin/access-rights";
    }

    @GetMapping("/{id}")
    public String edit(@PathVariable Long id, Model model) {
        model.addAttribute("role", load(id));
        model.addAttribute("groups", Permission.Group.values());
        model.addAttribute("permissions", Permission.values());
        model.addAttribute("adminRole", AdminBootstrap.ADMIN_ROLE);
        return "admin/access-rights-form";
    }

    @PostMapping("/{id}")
    public String save(@PathVariable Long id, @RequestParam(name = "permissions", required = false) List<Permission> selected,
                       RedirectAttributes redirect) {
        AppRole role = load(id);
        if (AdminBootstrap.ADMIN_ROLE.equals(role.getName())) {
            redirect.addFlashAttribute("error", "The Administrator role always has every permission.");
            return "redirect:/access-rights";
        }
        Set<Permission> granted = selected == null ? EnumSet.noneOf(Permission.class) : EnumSet.copyOf(selected);
        role.getPermissions().clear();
        role.getPermissions().addAll(granted);
        roles.save(role);
        redirect.addFlashAttribute("message", "Access rights for '" + role.getName()
                + "' saved. Users with this role get the change the next time they sign in.");
        return "redirect:/access-rights";
    }

    private AppRole load(Long id) {
        return roles.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}
