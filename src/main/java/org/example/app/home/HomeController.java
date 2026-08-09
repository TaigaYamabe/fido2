package org.example.app.home;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Home page for authenticated users.
 */
@Controller
@RequestMapping("/home")
public class HomeController {

    @GetMapping
    public String home(Authentication authentication, Model model) {
        String username = (authentication != null) ? authentication.getName() : "unknown";
        model.addAttribute("username", username);
        return "home/home";
    }
}
