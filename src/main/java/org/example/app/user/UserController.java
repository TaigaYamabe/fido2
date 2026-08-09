package org.example.app.user;

import org.example.domain.model.User;
import org.example.domain.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpSession;

/**
 * Handles user registration (username + email only, no password).
 */
@Controller
@RequestMapping("/register")
public class UserController {

    private static final Logger logger = LoggerFactory.getLogger(UserController.class);

    private final UserService userService;

    @Autowired
    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public String showForm(Model model) {
        model.addAttribute("userRegisterForm", new UserRegisterForm());
        return "user/register";
    }

    @PostMapping
    public String register(@Validated @ModelAttribute UserRegisterForm form,
                           BindingResult bindingResult,
                           HttpSession session,
                           RedirectAttributes redirectAttributes,
                           Model model) {
        if (bindingResult.hasErrors()) {
            return "user/register";
        }
        try {
            User user = userService.register(form.getUsername(), form.getEmail());
            // Store the username in session so the WebAuthn registration page can use it
            session.setAttribute("registeredUsername", user.getUsername());
            redirectAttributes.addFlashAttribute("successMessage",
                    "User registered! Now register your FIDO2 authenticator.");
            return "redirect:/webauthn/register";
        } catch (IllegalArgumentException e) {
            model.addAttribute("errorMessage", e.getMessage());
            return "user/register";
        }
    }
}
