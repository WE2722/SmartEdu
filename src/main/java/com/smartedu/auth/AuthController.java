package com.smartedu.auth;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Controller for authentication pages.
 */
@Controller
public class AuthController {
    
    @GetMapping("/login")
    public String login() {
        return "auth/login";
    }
    
    @GetMapping("/")
    public String home() {
        return "index";
    }
}
