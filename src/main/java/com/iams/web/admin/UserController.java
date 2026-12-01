package com.iams.web.admin;

import com.iams.domain.*;
import com.iams.repo.*;
import com.iams.security.CurrentUser;
import com.iams.security.PasswordPolicy;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Sign-in accounts. Passwords are only ever stored as bcrypt hashes and are never shown again;
 * an administrator can set a temporary one, which the user must change at next sign-in.
 */
@Controller
@RequestMapping("/users")
public class UserController {

    private final AppUserRepository users;
    private final EmployeeRepository employees;
    private final AppRoleRepository roles;
    private final PasswordEncoder encoder;
    private final CurrentUser currentUser;

    public UserController(AppUserRepository users, EmployeeRepository employees, AppRoleRepository roles,
                          PasswordEncoder encoder, CurrentUser currentUser) {
        this.users = users;
        this.employees = employees;
        this.roles = roles;
        this.encoder = encoder;
        this.currentUser = currentUser;
    }

    public static class UserForm {
        @NotBlank @Size(max = 60) @Pattern(regexp = "[A-Za-z0-9._-]+", message = "Use letters, digits, dot, dash or underscore only.")
        private String username;
        private Long employeeId;
        @NotNull(message = "Choose a role.") private Long roleId;
        private boolean enabled = true;
        private String newPassword;

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public Long getEmployeeId() { return employeeId; }
        public void setEmployeeId(Long employeeId) { this.employeeId = employeeId; }
        public Long getRoleId() { return roleId; }
        public void setRoleId(Long roleId) { this.roleId = roleId; }
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public String getNewPassword() { return newPassword; }
        public void setNewPassword(String newPassword) { this.newPassword = newPassword; }
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("users", users.findAll(Sort.by("username")));
        model.addAttribute("now", java.time.Instant.now());
        return "admin/users";
    }

    @GetMapping("/new")
    public String create(Model model) {
        model.addAttribute("form", new UserForm());
        return view(null, model);
    }

    @GetMapping("/{id}")
    public String edit(@PathVariable Long id, Model model) {
        AppUser user = load(id);
        UserForm form = new UserForm();
        form.setUsername(user.getUsername());
        form.setEmployeeId(user.getEmployee() == null ? null : user.getEmployee().getId());
        form.setRoleId(user.getRole().getId());
        form.setEnabled(user.isEnabled());
        model.addAttribute("form", form);
        return view(user, model);
    }

    private String view(AppUser user, Model model) {
        model.addAttribute("user", user);
        model.addAttribute("employees", employees.findByStatusOrderByFirstName(EmployeeStatus.ACTIVE));
        model.addAttribute("roles", roles.findAll(Sort.by("name")));
        model.addAttribute("minLength", PasswordPolicy.MIN_LENGTH);
        return "admin/user-form";
    }

    @PostMapping("/new")
    public String saveNew(@Valid @ModelAttribute("form") UserForm form, BindingResult result, Model model, RedirectAttributes redirect) {
        return save(new AppUser(), form, result, model, redirect);
    }

    @PostMapping("/{id}")
    public String saveExisting(@PathVariable Long id, @Valid @ModelAttribute("form") UserForm form, BindingResult result,
                               Model model, RedirectAttributes redirect) {
        return save(load(id), form, result, model, redirect);
    }

    private String save(AppUser user, UserForm form, BindingResult result, Model model, RedirectAttributes redirect) {
        boolean isNew = user.isNew();
        users.findByUsername(form.getUsername()).filter(u -> !u.getId().equals(user.getId()))
                .ifPresent(u -> result.rejectValue("username", "taken", "That username is already in use."));

        Employee employee = null;
        if (form.getEmployeeId() != null) {
            employee = employees.findById(form.getEmployeeId()).orElse(null);
            if (employee == null) {
                result.rejectValue("employeeId", "missing", "Choose an employee.");
            } else if (users.existsByEmployee(employee)
                    && (user.getEmployee() == null || !user.getEmployee().getId().equals(employee.getId()))) {
                result.rejectValue("employeeId", "taken", "This employee already has an account.");
            }
        }
        AppRole role = form.getRoleId() == null ? null : roles.findById(form.getRoleId()).orElse(null);
        if (form.getRoleId() != null && role == null) {
            result.rejectValue("roleId", "missing", "Choose a role.");
        }

        boolean settingPassword = form.getNewPassword() != null && !form.getNewPassword().isEmpty();
        if (isNew && !settingPassword) {
            result.rejectValue("newPassword", "required", "Set a temporary password for the new account.");
        } else if (settingPassword) {
            String problem = PasswordPolicy.check(form.getUsername(), form.getNewPassword());
            if (problem != null) result.rejectValue("newPassword", "weak", problem);
        }

        boolean editingSelf = !isNew && currentUser.principal().map(p -> p.getUserId().equals(user.getId())).orElse(false);
        if (editingSelf && !form.isEnabled()) {
            result.rejectValue("enabled", "self", "You can't disable your own account.");
        }

        if (result.hasErrors()) {
            return view(isNew ? null : user, model);
        }

        user.setUsername(form.getUsername());
        user.setEmployee(employee);
        user.setRole(role);
        user.setEnabled(form.isEnabled());
        if (settingPassword) {
            user.setPasswordHash(encoder.encode(form.getNewPassword()));
            user.setMustChangePassword(!editingSelf);
            user.setFailedAttempts(0);
            user.setLockedUntil(null);
        }
        users.save(user);
        redirect.addFlashAttribute("message", "Account '" + user.getUsername() + "' saved."
                + (settingPassword && !editingSelf ? " Give the user the temporary password; they'll be asked to change it." : ""));
        return "redirect:/users";
    }

    @PostMapping("/{id}/unlock")
    public String unlock(@PathVariable Long id, RedirectAttributes redirect) {
        AppUser user = load(id);
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        users.save(user);
        redirect.addFlashAttribute("message", "Account '" + user.getUsername() + "' unlocked.");
        return "redirect:/users";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        AppUser user = load(id);
        if (currentUser.principal().map(p -> p.getUserId().equals(id)).orElse(false)) {
            redirect.addFlashAttribute("error", "You can't delete your own account.");
        } else {
            users.delete(user);
            redirect.addFlashAttribute("message", "Account '" + user.getUsername() + "' deleted.");
        }
        return "redirect:/users";
    }

    private AppUser load(Long id) {
        return users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}
