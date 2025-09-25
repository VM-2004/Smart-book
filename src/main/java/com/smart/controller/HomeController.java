package com.smart.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.smart.dao.UserRepository;
import com.smart.entities.User;
import com.smart.helper.Message;

import jakarta.validation.Valid;

@Controller
public class HomeController {

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    @Autowired
    private UserRepository userRepository;

    // Home page
    @RequestMapping("/")
    public String home(Model model) {
        model.addAttribute("title", "Home - Smart Contact Manager");
        return "home";
    }

    // About page
    @RequestMapping("/about")
    public String about(Model model) {
        model.addAttribute("title", "About - Smart Contact Manager");
        return "about";
    }

    // Signup page
    @RequestMapping("/signup")
    public String signup(Model model) {
        model.addAttribute("title", "Register - Smart Contact Manager");
        model.addAttribute("user", new User());
        return "signup";
    }

    // Handle registration
    @RequestMapping(value = "/do_register", method = RequestMethod.POST)
    public String registerUser(@Valid @ModelAttribute("user") User user,
                               BindingResult bindingResult,
                               @RequestParam(value = "agreement", defaultValue = "false") boolean agreement,
                               Model model,
                               RedirectAttributes redirectAttributes) {

        try {
            // Validation errors
            if (bindingResult.hasErrors()) {
                model.addAttribute("title", "Register - Smart Contact Manager");
                return "signup"; // Stay on same page
            }

            // Terms not accepted
            if (!agreement) {
                model.addAttribute("message",
                        new Message("You must agree to the terms and conditions!", "alert-danger"));
                return "signup";
            }

            // Default user settings
            user.setRole("ROLE_USER");
            user.setEnabled(true);
            user.setImageUrl("default.png");

            // Encrypt password before saving
            user.setPassword(passwordEncoder.encode(user.getPassword()));

            // Save user
            userRepository.save(user);

            // Success flash message
            redirectAttributes.addFlashAttribute("message",
                    new Message("Successfully Registered! Please login now.", "alert-success"));

            return "redirect:/signup";

        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("message",
                    new Message("Something went wrong! Please try again.", "alert-danger"));
            return "signup";
        }
    }
    
    // Handler for custom login
    @GetMapping("/signin")
    public String customLogin(Model model) {
    	model.addAttribute("title", "Login - Smart Contact Manager");
    	return "login";
    }
}
