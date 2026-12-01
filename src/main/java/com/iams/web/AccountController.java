package com.iams.web;

import com.iams.domain.AppUser;
import com.iams.repo.AppUserRepository;
import com.iams.security.CurrentUser;
import com.iams.security.PasswordPolicy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/account/password")
public class AccountController {

    private final CurrentUser currentUser;
    private final AppUserRepository users;
    private final PasswordEncoder encoder;

    public AccountController(CurrentUser currentUser, AppUserRepository users, PasswordEncoder encoder) {
        this.currentUser = currentUser;
        this.users = users;
        this.encoder = encoder;
    }

    @GetMapping
    public String form(Model model) {
        AppUser user = currentUser.user();
        model.addAttribute("forced", user.isMustChangePassword());
        model.addAttribute("minLength", PasswordPolicy.MIN_LENGTH);
        return "account/password";
    }

    @PostMapping
    public String change(@RequestParam String currentPassword, @RequestParam String newPassword,
                         @RequestParam String confirmPassword, Model model, RedirectAttributes redirect) {
        AppUser user = currentUser.user();
        String error = null;
        if (!encoder.matches(currentPassword, user.getPasswordHash())) {
            error = "Your current password is not correct.";
        } else if (!newPassword.equals(confirmPassword)) {
            error = "The new passwords don't match.";
        } else if (encoder.matches(newPassword, user.getPasswordHash())) {
            error = "Choose a password different from your current one.";
        } else {
            error = PasswordPolicy.check(user.getUsername(), newPassword);
        }
        if (error != null) {
            model.addAttribute("error", error);
            model.addAttribute("forced", user.isMustChangePassword());
            model.addAttribute("minLength", PasswordPolicy.MIN_LENGTH);
            return "account/password";
        }
        user.setPasswordHash(encoder.encode(newPassword));
        user.setMustChangePassword(false);
        users.save(user);
        redirect.addFlashAttribute("message", "Your password has been changed.");
        return "redirect:/";
    }
}
