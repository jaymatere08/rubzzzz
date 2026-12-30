package com.rubiks.solver.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** Home and about pages. */
@Controller
public class CoreController {

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("pageTitle", "Rubik's Cube Solver");
        model.addAttribute("tagline", "Solve any cube. Step by step.");
        return "core/home";
    }

    @GetMapping({"/about", "/about/"})
    public String about(Model model) {
        model.addAttribute("developerName", "Jay Matere");
        return "core/about";
    }
}
